// Sustituye a nginx y a Node-RED dentro del navegador: los tests no necesitan Docker.
// - http://localhost:5500 -> los ficheros de frontend/
// - http://localhost:1880 -> un Node-RED de mentira con las solicitudes en memoria
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { test as base, expect } from '@playwright/test';

export { expect };

const FRONTEND = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../../../frontend');

const IDS = ['avila', 'burgos', 'leon', 'palencia', 'salamanca', 'segovia', 'soria', 'valladolid', 'zamora'];
const GROUPS = ['O_NEG', 'O_POS', 'A_NEG', 'A_POS', 'B_NEG', 'B_POS', 'AB_NEG', 'AB_POS'];
const COMPONENTS = ['HEMATIES', 'PLAQUETAS', 'PLASMA'];

class FakeNodeRed {
    constructor() {
        this.requests = Object.fromEntries(IDS.map((id) => [id, []]));
        this.coverage = Object.fromEntries(IDS.map((id) => [id, COMPONENTS.flatMap((component) =>
            GROUPS.map((bloodGroup) => ({ bloodGroup, component, available: 80, dailyDemand: 10, coverageDays: 8 })))]));
        this.offline = new Set();   // provincias que no responden
        this.down = false;          // Node-RED entero caído
        this.delays = {};           // provincia -> milisegundos que tarda en dar sus solicitudes
        this.nextError = null;      // { status, body } para la próxima petición que cambie algo
        this.calls = [];            // peticiones que cambian algo: { method, path, body }
        this.lastId = 0;
    }

    addRequest(province, data = {}) {
        const request = {
            id: ++this.lastId, hospital: 'Hospital de prueba', bloodGroup: 'O_NEG', component: 'HEMATIES', quantity: 2,
            urgent: false, status: 'PENDING', createdAt: new Date(Date.UTC(2026, 0, 1, 10, this.lastId)).toISOString(), ...data,
        };
        this.requests[province].unshift(request); // la API las da de la más reciente a la más antigua
        return request;
    }

    setCoverage(province, component, bloodGroup, coverageDays) {
        this.coverage[province].find((i) => i.component === component && i.bloodGroup === bloodGroup).coverageDays = coverageDays;
    }

    async handle(route) {
        if (this.down) return route.abort('connectionrefused');
        const req = route.request();
        const url = new URL(req.url());
        const method = req.method();
        const reply = (status, body) => route.fulfill({ status, json: body, headers: { 'Access-Control-Allow-Origin': '*' } });

        if (method !== 'GET') {
            this.calls.push({ method, path: url.pathname, body: req.postDataJSON() });
            if (this.nextError) {
                const { status, body } = this.nextError;
                this.nextError = null;
                return reply(status, body);
            }
        }
        if (url.pathname === '/api/coverage') {
            return reply(200, { centers: IDS.map((id) => (this.offline.has(id)
                ? { id, online: false, coverage: null, error: 'El centro no responde' }
                : { id, online: true, coverage: { items: this.coverage[id] }, error: null })) });
        }
        if (url.pathname === '/api/requests') {
            const status = url.searchParams.get('status');
            return reply(200, { unavailable: [...this.offline], requests: IDS.flatMap((id) => this.requests[id]
                .filter((r) => !status || r.status === status).map((r) => ({ ...r, province: { id, name: id } }))) });
        }

        const [, id, resource, requestId] = url.pathname.match(/^\/api\/centers\/([^/]+)\/([^/]+)(?:\/(\d+))?/) ?? [];
        if (!this.requests[id]) return reply(404, { error: 'No registrado' });
        if (this.offline.has(id)) return reply(502, { error: 'El banco de sangre no responde' });
        if (resource === 'coverage') return reply(200, { items: this.coverage[id] });
        if (method === 'GET') {
            const hospital = url.searchParams.get('hospital');
            const rows = this.requests[id].filter((r) => !hospital || r.hospital === hospital).map((r) => ({ ...r }));
            if (this.delays[id]) await new Promise((done) => setTimeout(done, this.delays[id]));
            return reply(200, rows);
        }
        if (method === 'POST') return reply(201, this.addRequest(id, req.postDataJSON()));
        const found = this.requests[id].find((r) => r.id === Number(requestId));
        if (!found) return reply(404, { error: `No existe la solicitud ${requestId}` });
        found.status = method === 'DELETE' ? 'CANCELLED' : req.postDataJSON().status;
        if (found.status === 'REJECTED') found.rejectionReason = req.postDataJSON().reason;
        if (found.status === 'ASSIGNED') {
            this.coverage[id].find((i) => i.bloodGroup === found.bloodGroup && i.component === found.component).available -= found.quantity;
        }
        return reply(200, found);
    }
}

export const test = base.extend({
    nodeRed: [async ({ page }, use) => {
        const nodeRed = new FakeNodeRed();
        await page.route('http://localhost:5500/**', (route) => {
            const { pathname } = new URL(route.request().url());
            return route.fulfill({ path: path.join(FRONTEND, pathname === '/' ? 'index.html' : pathname) });
        });
        await page.route('http://localhost:1880/**', (route) => nodeRed.handle(route));
        await use(nodeRed);
    }, { auto: true }],
});
