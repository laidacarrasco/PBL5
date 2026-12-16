// Pantalla de los hospitales: pedir sangre y ver el estado de sus solicitudes.
import { PROVINCES, BLOOD_GROUPS, COMPONENTS } from './config.js';
import { api } from './api.js';
import { groupLabel, componentLabel, statusLabel, dateLabel } from './format.js';
import { $, el } from './dom.js';

// Cada opción del desplegable es "provinciaId|hospital"
let province = PROVINCES[0];
let hospital = PROVINCES[0].hospitals[0];

function fillHospitals() {
    const select = $('#hospital-select');
    select.replaceChildren(...PROVINCES.map((p) => el('optgroup', { label: p.name },
        ...p.hospitals.map((h) => el('option', { value: `${p.id}|${h}`, text: h })))));
    select.addEventListener('change', () => {
        const [id, h] = select.value.split('|');
        province = PROVINCES.find((p) => p.id === id);
        hospital = h;
        $('#form-msg').textContent = '';
        loadRequests();
    });
}

async function loadRequests() {
    const body = $('#requests-table').tBodies[0];
    let rows = [];
    try {
        rows = await api.getRequests(province, { hospital });
    } catch {
        body.replaceChildren(el('tr', {}, el('td', { colspan: 8, class: 'muted', text: `Sin conexión con el banco de sangre de ${province.name}.` })));
        return;
    }
    if (rows.length === 0) {
        body.replaceChildren(el('tr', {}, el('td', { colspan: 8, class: 'muted', text: 'Este hospital todavía no ha hecho solicitudes.' })));
        return;
    }
    body.replaceChildren(...rows.map((r) => el('tr', {},
        el('td', { text: r.id }), el('td', { text: groupLabel(r.bloodGroup) }), el('td', { text: componentLabel(r.component) }),
        el('td', { text: r.quantity }), el('td', { class: r.urgent ? 'urgent' : '', text: r.urgent ? 'Sí' : 'No' }),
        el('td', { class: `status status-${r.status.toLowerCase()}`, text: statusLabel(r.status) }), el('td', { text: dateLabel(r.createdAt) }),
        el('td', {}, r.status === 'PENDING'
            ? el('button', { type: 'button', class: 'btn-secondary btn-small', text: 'Cancelar', onclick: () => cancel(r) })
            : el('span', { class: 'muted', text: '—' })))));
}

// Solo se puede cancelar mientras el centro no la ha aceptado (DELETE /requests/{id}).
// La solicitud no se borra: queda como «Cancelada».
async function cancel(r) {
    if (!window.confirm(`¿Cancelar la solicitud #${r.id} (${r.quantity} de ${groupLabel(r.bloodGroup)})?`)) return;
    const msg = $('#form-msg');
    try {
        await api.cancelRequest(province, r.id);
        msg.className = 'form-msg ok';
        msg.textContent = `Solicitud #${r.id} cancelada.`;
    } catch (err) {
        msg.className = 'form-msg error';
        msg.textContent = err.message;
    }
    await loadRequests();
}

async function submit(event) {
    event.preventDefault();
    const form = event.target;
    const msg = $('#form-msg');
    try {
        const created = await api.createRequest(province, {
            hospital,
            bloodGroup: form.bloodGroup.value,
            component: form.component.value,
            quantity: Number(form.quantity.value),
            urgent: form.urgent.checked,
        });
        msg.className = 'form-msg ok';
        msg.textContent = `Solicitud #${created.id} enviada al banco de sangre de ${province.name}.`;
        form.reset();
        await loadRequests();
    } catch (err) {
        msg.className = 'form-msg error';
        msg.textContent = err.message;
    }
}

function init() {
    fillHospitals();
    $('#group-select').replaceChildren(...BLOOD_GROUPS.map((g) => el('option', { value: g, text: groupLabel(g) })));
    $('#component-select').replaceChildren(...COMPONENTS.map((c) => el('option', { value: c, text: componentLabel(c) })));
    $('#request-form').addEventListener('submit', submit);
    $('#refresh-btn').addEventListener('click', loadRequests);
    loadRequests();
}

init();
