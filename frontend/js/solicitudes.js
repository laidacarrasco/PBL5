// Pantalla de los hospitales: pedir sangre y ver el estado de sus solicitudes.
import { PROVINCES, BLOOD_GROUPS, COMPONENTS, REFRESH_SECONDS, ROWS_PER_PAGE } from './config.js';
import { api } from './api.js';
import { groupLabel, componentLabel, dateLabel } from './format.js';
import { $, el, withMore, statusCell } from './dom.js';

// Cada opción del desplegable es "provinciaId|hospital"
let province = PROVINCES[0];
let hospital = PROVINCES[0].hospitals[0];
let visibleRows = ROWS_PER_PAGE;
let lastLoad = 0;   // número de la última carga pedida: las respuestas de cargas anteriores se ignoran

function fillHospitals() {
    const select = $('#hospital-select');
    select.replaceChildren(...PROVINCES.map((p) => el('optgroup', { label: p.name },
        ...p.hospitals.map((h) => el('option', { value: `${p.id}|${h}`, text: h })))));
    select.addEventListener('change', () => {
        const [id, h] = select.value.split('|');
        province = PROVINCES.find((p) => p.id === id);
        hospital = h;
        $('#form-msg').textContent = '';
        visibleRows = ROWS_PER_PAGE;
        // Se quitan las filas del hospital anterior: su botón «Cancelar» actuaría sobre la provincia nueva
        showTableMessage('Cargando…');
        loadRequests();
    });
}

function showTableMessage(text) {
    $('#requests-table').tBodies[0].replaceChildren(el('tr', {}, el('td', { colspan: 8, class: 'muted', text })));
}

async function loadRequests() {
    const thisLoad = ++lastLoad;
    let rows = [];
    try {
        rows = await api.getRequests(province, { hospital });
    } catch {
        if (thisLoad === lastLoad) showTableMessage(`Sin conexión con el banco de sangre de ${province.name}.`);
        return;
    }
    if (thisLoad !== lastLoad) return; // mientras tanto se ha pedido otra carga (p. ej. se ha cambiado de hospital)
    if (rows.length === 0) {
        showTableMessage('Este hospital todavía no ha hecho solicitudes.');
        return;
    }
    const tableRows = rows.map((r) => el('tr', {},
        el('td', { text: r.id }), el('td', { text: groupLabel(r.bloodGroup) }), el('td', { text: componentLabel(r.component) }),
        el('td', { text: r.quantity }), el('td', { class: r.urgent ? 'urgent' : '', text: r.urgent ? 'Sí' : 'No' }),
        statusCell(r), el('td', { text: dateLabel(r.createdAt) }),
        el('td', {}, r.status === 'PENDING'
            ? el('button', { type: 'button', class: 'btn-secondary btn-small', text: 'Cancelar', onclick: () => cancel(r) })
            : el('span', { class: 'muted', text: '—' }))));
    $('#requests-table').tBodies[0].replaceChildren(...withMore(tableRows, visibleRows, 8, () => {
        visibleRows += ROWS_PER_PAGE;
        loadRequests();
    }));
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
    // Así el hospital se entera solo de que le han aceptado o entregado una solicitud
    setInterval(loadRequests, REFRESH_SECONDS * 1000);
}

init();
