// Configuración del frontend.

// Un banco de sangre (API) por provincia de Castilla y León.
// Hospitales: los de la red pública (Sacyl) que aparecen en los datos de urgencias (F19).
// La url de cada provincia solo se usa si USE_ESB es false (llamada directa, sin Node-RED).
export const PROVINCES = [
    { id: 'avila', name: 'Ávila', url: 'http://localhost:8101', hospitals: ['Complejo Asistencial de Ávila'] },
    { id: 'burgos', name: 'Burgos', url: 'http://localhost:8102', hospitals: ['Complejo Asistencial Universitario de Burgos', 'Hospital Santiago Apóstol (Miranda de Ebro)', 'Hospital Santos Reyes (Aranda de Duero)'] },
    { id: 'leon', name: 'León', url: 'http://localhost:8103', hospitals: ['Complejo Asistencial Universitario de León', 'Hospital El Bierzo'] },
    { id: 'palencia', name: 'Palencia', url: 'http://localhost:8104', hospitals: ['Complejo Asistencial Universitario de Palencia'] },
    { id: 'salamanca', name: 'Salamanca', url: 'http://localhost:8105', hospitals: ['Complejo Asistencial Universitario de Salamanca'] },
    { id: 'segovia', name: 'Segovia', url: 'http://localhost:8106', hospitals: ['Complejo Asistencial de Segovia'] },
    { id: 'soria', name: 'Soria', url: 'http://localhost:8107', hospitals: ['Complejo Asistencial de Soria'] },
    { id: 'valladolid', name: 'Valladolid', url: 'http://localhost:8108', hospitals: ['Hospital Clínico Universitario de Valladolid', 'Hospital Universitario Río Hortega', 'Hospital de Medina del Campo'] },
    { id: 'zamora', name: 'Zamora', url: 'http://localhost:8109', hospitals: ['Complejo Asistencial de Zamora'] },
];

// ESB: la web habla solo con Node-RED, que conoce los bancos por el registry (discovery) y
// reenvía cada petición al banco de la provincia (proxy) o a todos a la vez (orquestación).
// Poner USE_ESB = false para volver a llamar directamente a cada banco (como antes del 16/12).
export const USE_ESB = true;
export const ESB_URL = 'http://localhost:1880';

// Umbrales del semáforo en días de cobertura. PROVISIONALES: pendientes de decidir en equipo.
export const RED_BELOW_DAYS = 3;
export const ORANGE_BELOW_DAYS = 5;

// Cada cuántos segundos se refrescan las pantallas.
export const REFRESH_SECONDS = 15;

// Cuántas solicitudes se ven de golpe en las listas (el resto, con «Ver más»).
export const ROWS_PER_PAGE = 20;

export const BLOOD_GROUPS = ['O_NEG', 'O_POS', 'A_NEG', 'A_POS', 'B_NEG', 'B_POS', 'AB_NEG', 'AB_POS'];
export const COMPONENTS = ['HEMATIES', 'PLAQUETAS', 'PLASMA'];
