// Pantalla del centro de donación de cada provincia: ver lo que piden sus hospitales,
// aceptar las solicitudes y marcarlas como entregadas.
import { PROVINCES, RED_BELOW_DAYS, ORANGE_BELOW_DAYS, REFRESH_SECONDS } from './config.js';
import { api } from './api.js';
import { groupLabel, componentLabel, statusLabel, dateLabel, days, int } from './format.js';
import { $, el } from './dom.js';

let province = PROVINCES[0];
let requests = [];

// Qué puede hacer el centro con cada estado (PUT /requests/{id}/status)
const NEXT_ACTION = {
    PENDING: { status: 'ASSIGNED', label: 'Aceptar', css: 'btn-primary' },
    ASSIGNED: { status: 'DELIVERED', label: 'Marcar entregada', css: 'btn-secondary' },
};

function fillCenters() {
    const select = $('#center-select');
    select.replaceChildren(...PROVINCES.map((p) => el('option', { value: p.id, text: `Centro de ${p.name}` })));
    select.addEventListener('change', () => {
        province = PROVINCES.find((p) => p.id === select.value);
        $('#action-msg').textContent = '';
        load();
    });
}

function visibleRequests() {
    const filter = $('#status-filter').value;
    const rows = filter === 'open'
        ? requests.filter((r) => r.status === 'PENDING' || r.status === 'ASSIGNED')
        : requests.filter((r) => !filter || r.status === filter);
    // Primero las urgentes pendientes, luego por fecha (la API ya las da de la más reciente a la más antigua)
    return [...rows].sort((a, b) => Number(b.urgent && b.status === 'PENDING') - Number(a.urgent && a.status === 'PENDING'));
}

function renderTable() {
    const body = $('#requests-table').tBodies[0];
    const rows = visibleRequests();
    if (rows.length === 0) {
        body.replaceChildren(el('tr', {}, el('td', { colspan: 9, class: 'muted', text: 'No hay solicitudes en este estado.' })));
        return;
    }
    body.replaceChildren(...rows.map((r) => {
        const next = NEXT_ACTION[r.status];
        const action = next
            ? el('button', { type: 'button', class: `${next.css} btn-small`, text: next.label, onclick: () => advance(r, next.status) })
            : el('span', { class: 'muted', text: '—' });
        return el('tr', {},
            el('td', { text: r.id }), el('td', { text: r.hospital }), el('td', { text: groupLabel(r.bloodGroup) }),
            el('td', { text: componentLabel(r.component) }), el('td', { text: r.quantity }),
            el('td', { class: r.urgent ? 'urgent' : '', text: r.urgent ? 'Sí' : 'No' }),
            el('td', { class: `status status-${r.status.toLowerCase()}`, text: statusLabel(r.status) }),
            el('td', { text: dateLabel(r.createdAt) }), el('td', {}, action));
    }));
}

function renderKpis() {
    const pending = requests.filter((r) => r.status === 'PENDING');
    const urgent = pending.filter((r) => r.urgent).length;
    $('#kpi-pending').textContent = int(pending.length);
    $('#kpi-pending-note').textContent = `${urgent} ${urgent === 1 ? 'urgente' : 'urgentes'}`;
    $('#kpi-assigned').textContent = int(requests.filter((r) => r.status === 'ASSIGNED').length);
}

function renderCoverage(coverage) {
    const items = coverage?.items ?? [];
    const red = items.filter((i) => i.coverageDays < RED_BELOW_DAYS);
    $('#kpi-red').textContent = coverage ? `${red.length} de ${items.length}` : '—';
    $('#kpi-red-note').textContent = `Menos de ${RED_BELOW_DAYS} días · stock de ejemplo`;

    const tight = items.filter((i) => i.coverageDays < ORANGE_BELOW_DAYS)
        .sort((a, b) => a.coverageDays - b.coverageDays || b.dailyDemand - a.dailyDemand)
        .slice(0, 6);
    const list = $('#tight-list');
    if (!coverage) {
        list.replaceChildren(el('p', { class: 'muted', text: `Sin conexión con el centro de ${province.name}.` }));
        return;
    }
    if (tight.length === 0) {
        list.replaceChildren(el('p', { class: 'muted', text: `Nada por debajo de ${ORANGE_BELOW_DAYS} días.` }));
        return;
    }
    list.replaceChildren(...tight.map((i) => el('div', { class: `alert ${i.coverageDays < RED_BELOW_DAYS ? 'red' : 'orange'}` },
        el('div', { class: 'alert-title', text: `${groupLabel(i.bloodGroup)} · ${componentLabel(i.component)}: ${days(i.coverageDays)} días` }),
        el('div', { class: 'alert-text', text: `${int(i.available)} unidades · se usan ${days(i.dailyDemand)} al día` }))));
}

async function load() {
    const [reqs, cov] = await Promise.allSettled([api.getRequests(province.url), api.getCoverage(province.url)]);
    if (reqs.status === 'fulfilled') {
        requests = reqs.value;
        renderTable();
    } else {
        requests = [];
        $('#requests-table').tBodies[0].replaceChildren(el('tr', {},
            el('td', { colspan: 9, class: 'muted', text: `Sin conexión con el centro de ${province.name}.` })));
    }
    renderKpis();
    renderCoverage(cov.status === 'fulfilled' ? cov.value : null);
}

async function advance(r, status) {
    const msg = $('#action-msg');
    try {
        await api.changeRequestStatus(province.url, r.id, status);
        msg.className = 'form-msg ok';
        msg.textContent = `Solicitud #${r.id} de ${r.hospital}: ${statusLabel(status).toLowerCase()}.`;
    } catch (err) {
        msg.className = 'form-msg error';
        msg.textContent = err.message;
    }
    await load();
}

function init() {
    fillCenters();
    $('#status-filter').addEventListener('change', renderTable);
    $('#refresh-btn').addEventListener('click', load);
    load();
    setInterval(load, REFRESH_SECONDS * 1000);
}

init();
