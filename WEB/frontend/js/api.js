// Cliente REST: todas las llamadas a las APIs de los bancos de sangre pasan por aquí.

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

export const api = {
    getCoverage: (baseUrl) => request(baseUrl, '/coverage'),
    getRequests: (baseUrl, filters = {}) => request(baseUrl, '/requests' + query(filters)),
    createRequest: (baseUrl, body) => request(baseUrl, '/requests', { method: 'POST', body: JSON.stringify(body) }),
    changeRequestStatus: (baseUrl, id, status) => request(baseUrl, `/requests/${id}/status`, { method: 'PUT', body: JSON.stringify({ status }) }),
};
