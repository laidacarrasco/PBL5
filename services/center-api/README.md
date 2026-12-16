# center-api

API REST del banco de sangre de una provincia de Castilla y León. Las 9 provincias usan la misma aplicación;
cada una se distingue por las variables `HEMONET_CENTER_ID`, `HEMONET_CENTER_NAME` y `HEMONET_CENTER_PROVINCE`.

## Paquetes (`com.hemonet.center`)

| Paquete | Qué contiene |
| --- | --- |
| `controller` | Endpoints REST. Solo reciben la petición y llaman al servicio. |
| `service` | Lógica de negocio: stock, cobertura (días que dura el stock) y demanda de referencia. |
| `repository` | Acceso a la base de datos (Spring Data JPA). |
| `domain` | Entidades y enumerados (unidad, solicitud, grupo, componente). |
| `dto` | Objetos que entran y salen por la API (JSON/XML). |
| `validation` | Validación contra los JSON Schema de `/contracts`. |
| `exception` | Errores y su traducción a respuestas HTTP. |
| `config` | Configuración (CORS, propiedades del centro, datos de demo). |

## Endpoints

| Método | Ruta | Qué hace |
| --- | --- | --- |
| GET | `/units` | Todas las unidades del centro |
| GET | `/stock` | Unidades que se pueden usar (ni apartadas ni caducadas) por grupo y componente. JSON o XML según `Accept` |
| GET | `/coverage` | Por grupo y componente: unidades, demanda media diaria y días de cobertura |
| GET | `/requests` | Solicitudes, de la más reciente a la más antigua. Filtros: `?status=PENDING`, `?hospital=...` |
| GET | `/requests/{id}` | Una solicitud (404 si no existe) |
| POST | `/requests` | Crea una solicitud en estado `PENDING`. 400 si no cumple el JSON Schema |
| PUT | `/requests/{id}/status` | El centro acepta (`ASSIGNED`: aparta las bolsas), marca como entregada (`DELIVERED`: salen del stock) o rechaza (`REJECTED`, con `reason` obligatorio). Cuerpo validado con `request-status-update.schema.json`. 409 si el cambio no está permitido o no hay bolsas suficientes |
| DELETE | `/requests/{id}` | El hospital cancela una solicitud `PENDING` → `CANCELLED` (se guarda como historial). 409 si ya está aceptada o entregada |

## Perfiles

| Perfil | Para qué |
| --- | --- |
| `dev` | H2 en memoria y datos de demo (por defecto, sin Docker) |
| `demo` | Carga un stock de ejemplo (entre 1,5 y 9 días de la demanda real) y lo repone en cada arranque |
| `postgres` | PostgreSQL (lo usa Docker; URL en `DB_URL`) |

## Tests y cobertura

`.\mvnw.cmd test` pasa los 70 tests y deja el informe de cobertura (JaCoCo) en `target/site/jacoco/index.html`.

## Demanda de referencia

`src/main/resources/data/demanda-referencia-2025.csv`: unidades al día por provincia, componente y grupo.
Se calcula como transfusiones de 2025 (F01, tabla 3) × reparto por grupo de las donaciones de 2025 (F16) / 365.
Supuesto: el reparto por grupo de los donantes se parece al de los receptores. Se sustituirá por las
predicciones del servicio de IA.

## Registro en Node-RED (ESB)

Si `HEMONET_REGISTRY_URL` tiene valor (en Docker `http://nodered:1880`), la API se da de alta en Node-RED al
arrancar y vuelve a avisar cada 30 s (`config/RegistryClient`), con la URL `HEMONET_CENTER_URL`. Sin esa
variable (tests, arranque local) no se registra. Ver `integration/node-red/README.md`.
