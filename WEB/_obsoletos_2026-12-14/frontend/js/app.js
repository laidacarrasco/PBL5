import { CENTERS, LOW_STOCK_THRESHOLD, BLOOD_GROUPS, COMPONENTS } from './config.js';
import { api } from './api.js';
import { groupLabel, componentLabel, statusLabel, dateLabel } from './format.js';

const $ = (selector) => document.querySelector(selector);

let currentCenter = CENTERS[0];

function fillSelect(select, values, labelFn) {
    select.innerHTML = values.map((v) => `<option value="${v}">${labelFn(v)}</option>`).join('');
}

function cell(text, className = '') {
    const td = document.createElement('td');
    td.textContent = text;
    if (className) td.className = className;
    return td;
}

// ---------- Stock ----------

async function loadStock() {
    const subtitle = $('#stock-subtitle');
    try {
        const stock = await api.getStock(currentCenter.url);
        subtitle.textContent = stock.centerName;
        renderStock(stock.items);
    } catch (err) {
        subtitle.textContent = `No se puede conectar con ${currentCenter.url} (${err.message})`;
        renderStock([]);
    }
}

function renderStock(items) {
    const table = $('#stock-table');
    table.tHead.innerHTML = '<tr><th>Componente</th>'
        + BLOOD_GROUPS.map((g) => `<th>${groupLabel(g)}</th>`).join('') + '</tr>';

    const available = new Map(items.map((i) => [`${i.component}|${i.bloodGroup}`, i.available]));
    const body = table.tBodies[0];
    body.replaceChildren();
    for (const component of COMPONENTS) {
        const tr = document.createElement('tr');
        tr.append(cell(componentLabel(component), 'row-head'));
        for (const group of BLOOD_GROUPS) {
            const n = available.get(`${component}|${group}`) ?? 0;
            tr.append(cell(n, n < LOW_STOCK_THRESHOLD ? 'low' : ''));
        }
        body.append(tr);
    }
}

// ---------- Solicitudes ----------

async function loadRequests() {
    const body = $('#requests-table').tBodies[0];
    body.replaceChildren();
    let requests = [];
    try {
        requests = await api.getRequests(currentCenter.url);
    } catch {
        // El error de conexión ya se muestra en el bloque de stock
    }
    if (requests.length === 0) {
        const tr = document.createElement('tr');
        const td = cell('Todavía no hay solicitudes.', 'muted');
        td.colSpan = 8;
        tr.append(td);
        body.append(tr);
        return;
    }
    for (const r of requests) {
        const tr = document.createElement('tr');
        tr.append(
            cell(r.id), cell(r.hospital), cell(groupLabel(r.bloodGroup)), cell(componentLabel(r.component)),
            cell(r.quantity), cell(r.urgent ? 'Sí' : 'No', r.urgent ? 'urgent' : ''),
            cell(statusLabel(r.status), `status status-${r.status.toLowerCase()}`), cell(dateLabel(r.createdAt)),
        );
        body.append(tr);
    }
}

async function submitRequest(event) {
    event.preventDefault();
    const form = event.target;
    const msg = $('#form-msg');
    const body = {
        hospital: form.hospital.value.trim(),
        bloodGroup: form.bloodGroup.value,
        component: form.component.value,
        quantity: Number(form.quantity.value),
        urgent: form.urgent.checked,
    };
    try {
        const created = await api.createRequest(currentCenter.url, body);
        msg.className = 'form-msg ok';
        msg.textContent = `Solicitud #${created.id} registrada (${statusLabel(created.status)}).`;
        form.reset();
        await loadRequests();
    } catch (err) {
        msg.className = 'form-msg error';
        msg.textContent = err.message;
    }
}

// ---------- Inicio ----------

function refresh() {
    loadStock();
    loadRequests();
}

function init() {
    const centerSelect = $('#center-select');
    centerSelect.innerHTML = CENTERS.map((c) => `<option value="${c.id}">${c.name}</option>`).join('');
    centerSelect.addEventListener('change', () => {
        currentCenter = CENTERS.find((c) => c.id === centerSelect.value);
        $('#form-msg').textContent = '';
        refresh();
    });

    fillSelect($('#group-select'), BLOOD_GROUPS, groupLabel);
    fillSelect($('#component-select'), COMPONENTS, componentLabel);
    $('#low-threshold').textContent = LOW_STOCK_THRESHOLD;
    $('#request-form').addEventListener('submit', submitRequest);
    $('#refresh-btn').addEventListener('click', refresh);

    refresh();
}

init();
