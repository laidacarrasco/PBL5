// Textos y números tal como se muestran al usuario.

export const groupLabel = (g) => g.replace('_NEG', '−').replace('_POS', '+');

const COMPONENT_LABELS = { HEMATIES: 'Hematíes', PLAQUETAS: 'Plaquetas', PLASMA: 'Plasma' };
export const componentLabel = (c) => COMPONENT_LABELS[c] ?? c;

const STATUS_LABELS = { PENDING: 'Pendiente', ASSIGNED: 'Aceptada', DELIVERED: 'Entregada', CANCELLED: 'Cancelada', REJECTED: 'Rechazada' };
export const statusLabel = (s) => STATUS_LABELS[s] ?? s;

export const dateLabel = (iso) => new Date(iso).toLocaleString('es-ES', { dateStyle: 'short', timeStyle: 'short' });

export const timeLabel = (date) => date.toLocaleTimeString('es-ES', { hour: '2-digit', minute: '2-digit', second: '2-digit' });

const intFormat = new Intl.NumberFormat('es-ES');
export const int = (n) => intFormat.format(n);

const oneDecimal = new Intl.NumberFormat('es-ES', { minimumFractionDigits: 1, maximumFractionDigits: 1 });
export const days = (d) => (d >= 99 ? '+99' : oneDecimal.format(d));
export const percent = (p) => `${p > 0 ? '+' : ''}${oneDecimal.format(p)} %`;
