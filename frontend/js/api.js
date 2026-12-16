// Cliente REST: todas las llamadas de la web pasan por aquí.
// Con USE_ESB (config.js) van a Node-RED; si no, directamente a la API de cada provincia.
import { USE_ESB, ESB_URL } from './config.js';

async function request(baseUrl, path, options = {}) {
    const response = await fetch(baseUrl + path, {
        headers: { 'Accept': 'application/json', 'Content-Type': 'application/json' },
        ...options,
    });
    const data = await response.json().catch(() => null);
    if (!response.ok) {
        const details = data?.details?.length ? ': ' + data.details.join('; ') : '';
        throw new Error((data?.error ?? `Error ${response.status}`) + details);
    }
    return data;
}

function query(params) {
    const q = new URLSearchParams(Object.entries(params).filter(([, v]) => v != null && v !== ''));
    return q.toString() ? `?${q}` : '';
}

// Dirección del banco de sangre de una provincia: a través de Node-RED (proxy) o directa.
const center = (province) => (USE_ESB ? `${ESB_URL}/api/centers/${province.id}` : province.url);

export const api = {
    // Un banco de sangre (una provincia)
    getCoverage: (province) => request(center(province), '/coverage'),
    getRequests: (province, filters = {}) => request(center(province), '/requests' + query(filters)),
    createRequest: (province, body) => request(center(province), '/requests', { method: 'POST', body: JSON.stringify(body) }),
    changeRequestStatus: (province, id, status, reason) => request(center(province), `/requests/${id}/status`, { method: 'PUT', body: JSON.stringify({ status, reason }) }),
    cancelRequest: (province, id) => request(center(province), `/requests/${id}`, { method: 'DELETE' }),

    // Toda la región de una vez: Node-RED pregunta a los 9 bancos y junta las respuestas (orquestación)
    getRegionalCoverage: () => request(ESB_URL, '/api/coverage'),
    getRegionalRequests: (filters = {}) => request(ESB_URL, '/api/requests' + query(filters)),
    getRegistry: () => request(ESB_URL, '/registry'),
};
