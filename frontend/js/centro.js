// Pantalla del centro de donación de cada provincia: ver lo que piden sus hospitales,
// aceptar las solicitudes (se apartan las bolsas), rechazarlas o marcarlas como entregadas.
import { PROVINCES, RED_BELOW_DAYS, ORANGE_BELOW_DAYS, REFRESH_SECONDS, ROWS_PER_PAGE } from './config.js';
import { api } from './api.js';
import { groupLabel, componentLabel, statusLabel, dateLabel, days, int } from './format.js';
import { $, el, withMore, statusCell } from './dom.js';

let province = PROVINCES[0];
let requests = [];
let coverage = null;     // stock y cobertura del centro (null si no se han podido leer)
let visibleRows = ROWS_PER_PAGE;
let rejecting = null;    // solicitud de la ventana «Rechazar» (es modal: mientras está abierta no se puede cambiar de centro)
let lastLoad = 0;   // número de la última carga pedida: las respuestas de cargas anteriores se ignoran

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
        // Se quitan las filas del centro anterior: sus botones actuarían sobre el centro nuevo
        requests = [];
        coverage = null;
        visibleRows = ROWS_PER_PAGE;
        showTableMessage('Cargando…');
        load();
    });
}

function visibleRequests() {
    const filter = $('#status-filter').value;
    const rows = filter === 'open'
        ? requests.filter((r) => r.status === 'PENDING' || r.status === 'ASSIGNED')
        : requests.filter((r) => !filter || r.status === filter);
    // El historial, de lo más reciente a lo más antiguo (así lo da ya la API)
    if (filter !== 'open' && filter !== 'PENDING') return rows;
    // Lo que hay que atender: urgentes pendientes, luego las demás pendientes y luego las aceptadas;
    // dentro de cada grupo, por orden de llegada (el mismo criterio que la cola de la simulación de SO)
    const turn = (r) => (r.status !== 'PENDING' ? 2 : r.urgent ? 0 : 1);
    return [...rows].sort((a, b) => turn(a) - turn(b) || a.createdAt.localeCompare(b.createdAt));
}

// Bolsas libres de lo que pide la solicitud (null si no se sabe). Las ya apartadas no cuentan.
const freeUnits = (r) => coverage?.items.find((i) => i.bloodGroup === r.bloodGroup && i.component === r.component)?.available ?? null;

const isShort = (r) => r.status === 'PENDING' && freeUnits(r) !== null && freeUnits(r) < r.quantity;

function stockCell(r) {
    if (r.status === 'ASSIGNED') return el('td', { class: 'muted', text: 'Apartadas' });
    const free = r.status === 'PENDING' ? freeUnits(r) : null;
    if (free === null) return el('td', { class: 'muted', text: '—' });
    const missing = r.quantity - free;
    return missing > 0
        ? el('td', { class: 'short', text: `${int(free)} (${missing === 1 ? 'falta' : 'faltan'} ${int(missing)})` })
        : el('td', { text: int(free) });
}

function actionCell(r) {
    const next = NEXT_ACTION[r.status];
    if (!next) return el('td', { class: 'muted', text: '—' });
    const button = el('button', { type: 'button', class: `${next.css} btn-small`, text: next.label, onclick: () => advance(r, next.status) });
    // La API también lo comprueba (409): esto solo evita pulsar para nada
    button.disabled = isShort(r);
    if (button.disabled) button.title = 'No hay bolsas suficientes';
    const reject = r.status === 'PENDING'
        ? el('button', { type: 'button', class: 'btn-secondary btn-small', text: 'Rechazar', onclick: () => openReject(r) })
        : null;
    return el('td', {}, el('div', { class: 'actions' }, ...[button, reject].filter(Boolean)));
}

function showTableMessage(text) {
    $('#requests-table').tBodies[0].replaceChildren(el('tr', {}, el('td', { colspan: 10, class: 'muted', text })));
}

function renderTable() {
    const body = $('#requests-table').tBodies[0];
    const rows = visibleRequests();
    if (rows.length === 0) {
        showTableMessage('No hay solicitudes en este estado.');
        return;
    }
    const tableRows = rows.map((r) => el('tr', {},
        el('td', { text: r.id }), el('td', { text: r.hospital }), el('td', { text: groupLabel(r.bloodGroup) }),
        el('td', { text: componentLabel(r.component) }), el('td', { text: r.quantity }), stockCell(r),
        el('td', { class: r.urgent ? 'urgent' : '', text: r.urgent ? 'Sí' : 'No' }),
        statusCell(r), el('td', { text: dateLabel(r.createdAt) }), actionCell(r)));
    body.replaceChildren(...withMore(tableRows, visibleRows, 10, () => {
        visibleRows += ROWS_PER_PAGE;
        renderTable();
    }));
}

function renderKpis() {
    const pending = requests.filter((r) => r.status === 'PENDING');
    const urgent = pending.filter((r) => r.urgent).length;
    $('#kpi-pending').textContent = int(pending.length);
    $('#kpi-pending-note').textContent = `${urgent} ${urgent === 1 ? 'urgente' : 'urgentes'}`;
    $('#kpi-assigned').textContent = int(requests.filter((r) => r.status === 'ASSIGNED').length);
}

function renderCoverage() {
    const items = coverage?.items ?? [];
    const red = items.filter((i) => i.coverageDays < RED_BELOW_DAYS);
    $('#kpi-red').textContent = coverage ? `${red.length} de ${items.length}` : '—';
    $('#kpi-red-note').textContent = `Duran menos de ${RED_BELOW_DAYS} días`;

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
    const thisLoad = ++lastLoad;
    const [reqs, cov] = await Promise.allSettled([api.getRequests(province), api.getCoverage(province)]);
    if (thisLoad !== lastLoad) return; // mientras tanto se ha pedido otra carga (p. ej. se ha cambiado de centro)
    coverage = cov.status === 'fulfilled' ? cov.value : null;
    if (reqs.status === 'fulfilled') {
        requests = reqs.value;
        renderTable();
    } else {
        requests = [];
        showTableMessage(`Sin conexión con el centro de ${province.name}.`);
    }
    renderKpis();
    renderCoverage();
}

function openReject(r) {
    rejecting = r;
    $('#reject-summary').textContent = `#${r.id} · ${r.hospital} · ${r.quantity} de ${groupLabel(r.bloodGroup)} (${componentLabel(r.component)})`;
    $('#reject-form').reset();
    $('#reject-dialog').showModal();
}

async function confirmReject(event) {
    event.preventDefault();
    const reason = event.target.reason.value.trim();
    $('#reject-dialog').close();
    await advance(rejecting, 'REJECTED', reason);
}

async function advance(r, status, reason) {
    const msg = $('#action-msg');
    try {
        await api.changeRequestStatus(province, r.id, status, reason);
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
    $('#status-filter').addEventListener('change', () => { visibleRows = ROWS_PER_PAGE; renderTable(); });
    $('#reject-form').addEventListener('submit', confirmReject);
    $('#reject-close').addEventListener('click', () => $('#reject-dialog').close());
    $('#refresh-btn').addEventListener('click', load);
    load();
    setInterval(load, REFRESH_SECONDS * 1000);
}

init();
