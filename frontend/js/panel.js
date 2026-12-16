// Panel regional del Chemcyl: semáforo de cobertura, avisos y demanda real.
import { PROVINCES, BLOOD_GROUPS, COMPONENTS, RED_BELOW_DAYS, ORANGE_BELOW_DAYS, REFRESH_SECONDS, USE_ESB } from './config.js';
import { api } from './api.js';
import { groupLabel, componentLabel, int, days, percent, timeLabel } from './format.js';
import { $, el } from './dom.js';
import { columnChart } from './chart.js';

let component = 'HEMATIES';
let scope = 'Castilla y León';
let f01 = null;              // series reales F01
let coverage = new Map();    // provinceId -> respuesta de /coverage (o null si no responde)
let pending = null;          // solicitudes pendientes de todas las provincias (null = no se han podido leer)

const MAX_URGENT = 6;        // solicitudes urgentes que se ven en «Avisos»

const level = (d) => (d < RED_BELOW_DAYS ? 'red' : d < ORANGE_BELOW_DAYS ? 'orange' : 'green');
const LEVEL_LABEL = { red: 'Rojo', orange: 'Naranja', green: 'Verde' };

// ---------- Datos ----------

let esbStatus = '';          // texto con el estado de Node-RED y del registry

// Con Node-RED: dos llamadas para toda la región (Node-RED pregunta a los 9 bancos).
async function loadViaEsb() {
    const [cov, reqs] = await Promise.allSettled([api.getRegionalCoverage(), api.getRegionalRequests({ status: 'PENDING' })]);
    if (cov.status === 'rejected') {
        coverage = new Map();
        pending = null;
        esbStatus = `Node-RED no responde (${cov.reason.message}). Comprueba que el contenedor «nodered» está arrancado.`;
        return;
    }
    const centers = cov.value.centers;
    coverage = new Map(centers.filter((c) => c.online).map((c) => [c.id, c.coverage]));
    pending = reqs.status === 'fulfilled'
        ? reqs.value.requests.map((x) => ({ ...x, province: PROVINCES.find((p) => p.id === x.province.id) ?? { name: x.province.name } }))
        : null;
    const online = centers.filter((c) => c.online).length;
    esbStatus = `${online} de ${PROVINCES.length} bancos de sangre conectados · actualizado a las ${timeLabel(new Date())}`;
}

// Sin Node-RED: una llamada a cada banco.
async function loadDirect() {
    const results = await Promise.allSettled(PROVINCES.map((p) => api.getCoverage(p)));
    coverage = new Map(PROVINCES.map((p, i) => [p.id, results[i].status === 'fulfilled' ? results[i].value : null]));

    const reqs = await Promise.allSettled(PROVINCES.map((p) => api.getRequests(p, { status: 'PENDING' })));
    pending = reqs.flatMap((r, i) => (r.status === 'fulfilled' ? r.value.map((x) => ({ ...x, province: PROVINCES[i] })) : []));
    esbStatus = `Conexión directa con los bancos de sangre, sin Node-RED · actualizado a las ${timeLabel(new Date())}`;
}

const loadLive = () => (USE_ESB ? loadViaEsb() : loadDirect());

function itemsFor(provinceId) {
    const c = coverage.get(provinceId);
    return c ? c.items.filter((i) => i.component === component) : null;
}

// ---------- Pintar ----------

function renderKpis() {
    const series = f01.series['Castilla y León'][component];
    const v25 = series['2025'], v24 = series['2024'];
    $('#kpi-real-label').textContent = `${componentLabel(component)}: unidades transfundidas en 2025`;
    $('#kpi-real').textContent = int(v25);
    $('#kpi-real-note').textContent = `Dato real · ${percent(((v25 - v24) / v24) * 100)} frente a 2024`;

    let red = 0, total = 0;
    const redByGroup = Object.fromEntries(BLOOD_GROUPS.map((g) => [g, 0]));
    for (const p of PROVINCES) {
        for (const i of itemsFor(p.id) ?? []) {
            total++;
            if (level(i.coverageDays) === 'red') { red++; redByGroup[i.bloodGroup]++; }
        }
    }
    $('#kpi-red').textContent = `${red} de ${total}`;
    $('#kpi-red-note').textContent = `Duran menos de ${RED_BELOW_DAYS} días`;

    const worst = BLOOD_GROUPS.reduce((a, b) => (redByGroup[b] > redByGroup[a] ? b : a));
    $('#kpi-group').textContent = redByGroup[worst] > 0 ? groupLabel(worst) : '—';
    $('#kpi-group-note').textContent = redByGroup[worst] > 0 ? `En rojo en ${redByGroup[worst]} provincias` : 'Ningún grupo en rojo';

    if (!pending) {
        $('#kpi-pending').textContent = '—';
        $('#kpi-pending-note').textContent = 'No se han podido leer';
        return;
    }
    const urgent = pending.filter((r) => r.urgent).length;
    $('#kpi-pending').textContent = int(pending.length);
    $('#kpi-pending-note').textContent = `${urgent} ${urgent === 1 ? 'urgente' : 'urgentes'} · todos los componentes`;
}

function renderLegend() {
    $('#legend').replaceChildren(
        el('span', {}, el('span', { class: 'chip red', text: `<${RED_BELOW_DAYS}` }), ' Rojo'),
        el('span', {}, el('span', { class: 'chip orange', text: `${RED_BELOW_DAYS}–${ORANGE_BELOW_DAYS}` }), ' Naranja'),
        el('span', {}, el('span', { class: 'chip green', text: `≥${ORANGE_BELOW_DAYS}` }), ' Verde'),
        el('span', { class: 'muted', text: 'Umbrales provisionales' }),
    );
}

function renderTable() {
    const table = $('#coverage-table');
    table.tHead.replaceChildren(el('tr', {},
        el('th', { scope: 'col', class: 'prov', text: 'Provincia' }),
        ...BLOOD_GROUPS.map((g) => el('th', { scope: 'col', text: groupLabel(g) }))));

    const rows = PROVINCES.map((p) => {
        const items = itemsFor(p.id);
        const tr = el('tr', {}, el('th', { scope: 'row', class: 'prov', text: p.name }));
        if (!items) {
            tr.append(el('td', { colspan: BLOOD_GROUPS.length, class: 'offline', text: 'Sin conexión con el banco de sangre' }));
            return tr;
        }
        for (const g of BLOOD_GROUPS) {
            const i = items.find((x) => x.bloodGroup === g);
            const lv = level(i.coverageDays);
            const chip = el('span', { class: `chip ${lv}`, text: days(i.coverageDays) });
            chip.title = `${LEVEL_LABEL[lv]} · ${i.available} unidades · ${days(i.dailyDemand)} al día`;
            // Las unidades van siempre a la vista: en grupos raros muchos días pueden ser muy pocas bolsas
            tr.append(el('td', {}, chip, el('span', { class: 'units', text: `${int(i.available)} ud.` })));
        }
        return tr;
    });
    table.tBodies[0].replaceChildren(...rows);
}

function renderAlerts() {
    const box = $('#alerts');
    const lows = [];
    for (const p of PROVINCES) {
        for (const i of itemsFor(p.id) ?? []) {
            if (level(i.coverageDays) === 'red') lows.push({ p, i });
        }
    }
    // Primero lo que dura menos; a igualdad, lo que más se gasta
    lows.sort((a, b) => a.i.coverageDays - b.i.coverageDays || b.i.dailyDemand - a.i.dailyDemand);

    const urgent = (pending ?? []).filter((r) => r.urgent && r.component === component);
    const cards = [
        ...urgent.slice(0, MAX_URGENT).map((r) => el('div', { class: 'alert red' },
            el('div', { class: 'alert-title', text: `${r.province.name} pide ${r.quantity} ${r.quantity === 1 ? 'unidad' : 'unidades'} de ${groupLabel(r.bloodGroup)} (urgente)` }),
            el('div', { class: 'alert-text', text: `${r.hospital} · solicitud #${r.id}, pendiente de aceptar` }))),
        urgent.length > MAX_URGENT ? el('p', { class: 'muted small', text: `Y ${urgent.length - MAX_URGENT} solicitudes urgentes más.` }) : null,
        ...lows.slice(0, 6).map(({ p, i }) => el('div', { class: 'alert red' },
            el('div', { class: 'alert-title', text: `${p.name} · ${groupLabel(i.bloodGroup)}` }),
            el('div', { class: 'alert-text', text: `Cubre ${days(i.coverageDays)} días: ${i.available} unidades para ${days(i.dailyDemand)} al día.` }))),
    ].filter(Boolean);
    if (cards.length === 0) cards.push(el('p', { class: 'muted', text: `Ninguna provincia por debajo de ${RED_BELOW_DAYS} días en ${componentLabel(component).toLowerCase()}.` }));
    box.replaceChildren(...cards);
}

function renderHistory() {
    const series = f01.series[scope][component];
    const points = Object.keys(series).sort().map((y) => ({ label: y, value: series[y] }));
    $('#hist-subtitle').textContent = `${componentLabel(component)} en ${scope}, unidades por año. Fuente: ${f01.fuente}.`;
    const svg = $('#history-chart');
    svg.setAttribute('aria-label', `${componentLabel(component)} en ${scope}: ` + points.map((p) => `${p.label} ${int(p.value)}`).join(', '));
    columnChart(svg, points, int);
}

function renderAll() {
    $('#esb-status').textContent = esbStatus;
    renderKpis();
    renderTable();
    renderAlerts();
    renderHistory();
}

// ---------- Inicio ----------

async function refresh() {
    await loadLive();
    renderAll();
}

async function init() {
    f01 = await (await fetch('data/f01-transfusiones.json')).json();

    const compSelect = $('#component-select');
    compSelect.replaceChildren(...COMPONENTS.map((c) => el('option', { value: c, text: componentLabel(c) })));
    compSelect.addEventListener('change', () => { component = compSelect.value; renderAll(); });

    const scopeSelect = $('#scope-select');
    scopeSelect.replaceChildren(...['Castilla y León', ...PROVINCES.map((p) => p.name)].map((s) => el('option', { value: s, text: s })));
    scopeSelect.addEventListener('change', () => { scope = scopeSelect.value; renderHistory(); });

    $('#about-link').addEventListener('click', () => { $('#about').open = true; });
    $('#refresh-seconds').textContent = REFRESH_SECONDS;
    renderLegend();
    await refresh();
    setInterval(refresh, REFRESH_SECONDS * 1000);
}

init();
