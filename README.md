# HemoNet · Web

Panel para que el **Chemcyl** vea dónde va a faltar sangre en Castilla y León y reparta las solicitudes de los
hospitales. Cada provincia tiene su banco de sangre (una API igual para todas) y la web las consulta todas.
Arquitectura de referencia: [docs/arquitectura.jpg](docs/arquitectura.jpg).

## Estructura

```
.
├── contracts/              Contratos compartidos entre servicios
│   ├── json-schema/        JSON Schema de los cuerpos de las peticiones
│   └── xsd/                XSD de las respuestas en XML
├── services/
│   ├── center-api/         API REST del banco de sangre de una provincia (Java 17 + Spring Boot)
│   ├── os-simulation/      Simulación de SO conectada a la web (copia, Java 25)
│   └── forecast-api/       Servicio de predicción (Python/FastAPI) · pendiente
├── integration/
│   └── node-red/           Node-RED como ESB: registro, descubrimiento, orquestación, proxy
├── frontend/               Web: pantallas de Hospital, Centro de donación y Panel del Chemcyl (HTML + CSS + JS)
├── tests/
│   └── ui/                 Tests de interfaz con Playwright
├── infra/
│   └── postgres/           Script que crea una base de datos por provincia
├── docs/                   Arquitectura, decisiones, registro de cambios y estado del proyecto
└── docker-compose.yml      Levanta todo con un comando
```

## Estado (16/12/2026)

Resumen por criterio de la rúbrica, lo que falta y las mejoras: [docs/estado-del-proyecto.md](docs/estado-del-proyecto.md).
Historial de cambios y decisiones: [docs/registro-de-cambios.md](docs/registro-de-cambios.md).


| Pieza | Estado |
| --- | --- |
| center-api | Una instancia por provincia. `GET /coverage` (días que cubre el stock), `GET /stock` (JSON y XML), `GET /units`, `GET/POST /requests` (filtros por estado y hospital, validación con JSON Schema), `PUT /requests/{id}/status` (aceptar, entregar y rechazar; mueve el stock), `DELETE /requests/{id}` (cancelar), registro en Node-RED. 70 tests. |
| frontend | `index.html`: panel del Chemcyl (semáforo por provincia y grupo, avisos, demanda real F01). `solicitudes.html`: el hospital pide sangre, ve sus solicitudes y cancela las pendientes. `centro.html`: el centro de la provincia acepta o rechaza las solicitudes y las marca como entregadas. |
| Node-RED | ESB: los bancos se registran solos; descubrimiento, orquestación, XML→JSON y proxy. La web pasa por aquí. Ver `integration/node-red/README.md`. |
| os-simulation | Simulación de SO conectada: hospitales que piden y Allocator que atiende por las APIs. API de control en el 8090. 10 tests. |
| Docker | PostgreSQL 16 (una base de datos por provincia), 9 APIs, la web, Node-RED y (con perfil) la simulación. |
| Forecast (IA), campañas | Pendiente |

**Qué es real y qué no:** la demanda media diaria de cada provincia sale de datos reales (F01 2025 repartido por
grupo con las donaciones de F16 2025, ver `services/center-api/src/main/resources/data/`). El stock es de ejemplo.

Las decisiones que faltan por tomar en equipo están en [docs/decisiones-pendientes.md](docs/decisiones-pendientes.md).

## Cómo arrancarlo con Docker (recomendado)

Requisito: **Docker Desktop** abierto. Desde la raíz del proyecto:

```powershell
docker compose up -d --build
# con la simulación de SO pidiendo y atendiendo solicitudes sola:
docker compose --profile simulacion up -d --build
```

| Servicio | Dirección |
| --- | --- |
| Web: panel del Chemcyl | http://localhost:5500 |
| Web: hospital | http://localhost:5500/solicitudes.html |
| Web: centro de donación | http://localhost:5500/centro.html |
| APIs de las provincias | http://localhost:8101 (Ávila) … http://localhost:8109 (Zamora), por orden alfabético. Swagger en `/swagger-ui.html` |
| Node-RED (ESB) | http://localhost:1880 (editor) · http://localhost:1880/registry |
| Simulación de SO (con `--profile simulacion`) | http://localhost:8090/status |
| PostgreSQL 16 | `localhost:5432`, usuario y contraseña `hemonet` (solo para desarrollo) |

Cada provincia guarda sus datos en su propia base de datos (`bank_avila` … `bank_zamora`) dentro del mismo
PostgreSQL. Las 9 APIs juntas usan unos 2,3 GB de memoria.

- Ver logs: `docker compose logs -f bank-zamora`
- Parar: `docker compose down`
- Parar y borrar los datos: `docker compose down -v`

## Cómo arrancarlo sin Docker (desarrollo)

Requisitos: **JDK 17 o superior**. No hace falta instalar Maven: el proyecto trae `mvnw`.

### 1. API de una provincia

Desde `services/center-api` (por defecto arranca Valladolid en el puerto 8081, con H2 en memoria):

```powershell
.\mvnw.cmd spring-boot:run
```

Sin Docker, cambia las URL de `frontend/js/config.js` a los puertos que uses.

### 2. Frontend

El frontend usa módulos de JavaScript, así que hay que servirlo por HTTP (abrir el fichero con doble clic no funciona).
Desde `frontend/`: VS Code con **Live Server**, o `python -m http.server 5500` y abrir http://localhost:5500

### 3. Tests

```powershell
cd services/center-api
.\mvnw.cmd test        # cobertura en target/site/jacoco/index.html
```

Tests de interfaz (no necesitan Docker): ver [tests/ui/README.md](tests/ui/README.md).

## Convenciones

- Código y nombres técnicos en inglés; textos para el usuario y documentación en castellano.
- Cada servicio es independiente y tiene su propia carpeta dentro de `services/`.
- Un cambio en un contrato (`contracts/`) afecta a todos los servicios que lo usan: se revisa en equipo.
