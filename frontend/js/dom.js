// Pequeñas ayudas para construir el DOM sin innerHTML con datos.
import { statusLabel } from './format.js';

export const $ = (selector) => document.querySelector(selector);

export function el(tag, attrs = {}, ...children) {
    const node = document.createElement(tag);
    for (const [k, v] of Object.entries(attrs)) {
        if (k === 'class') node.className = v;
        else if (k === 'text') node.textContent = v;
        else if (k.startsWith('on') && typeof v === 'function') node.addEventListener(k.slice(2), v);
        else node.setAttribute(k, v);
    }
    node.append(...children.filter((c) => c != null));
    return node;
}

/** Deja solo las primeras filas de una tabla y añade un botón «Ver más» si quedan otras. */
export function withMore(rows, limit, colspan, onMore) {
    if (rows.length <= limit) return rows;
    return [...rows.slice(0, limit), el('tr', {}, el('td', { colspan, class: 'more' },
        el('button', { type: 'button', class: 'btn-secondary btn-small', text: `Ver más (quedan ${rows.length - limit})`, onclick: onMore })))];
}

/** Celda con el estado de una solicitud y, si el centro la ha rechazado, el motivo. */
export const statusCell = (r) => el('td', {},
    el('span', { class: `status status-${r.status.toLowerCase()}`, text: statusLabel(r.status) }),
    r.rejectionReason ? el('span', { class: 'reason', text: r.rejectionReason }) : null);
