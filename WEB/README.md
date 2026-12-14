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
│   └── forecast-api/       Servicio de predicción (Python/FastAPI) · pendiente
├── integration/
│   └── node-red/           Flujos de Node-RED (ESB) · pendiente
├── frontend/               Web: panel del Chemcyl y pantalla de solicitudes de hospitales (HTML + CSS + JS)
├── infra/
│   └── postgres/           Script que crea una base de datos por provincia
├── docs/                   Arquitectura y decisiones
└── docker-compose.yml      Levanta todo con un comando
```

## Estado (14/12/2026)

| Pieza | Estado |
| --- | --- |
| center-api | Una instancia por provincia. `GET /coverage` (días que cubre el stock), `GET /stock` (JSON y XML), `GET /units`, `GET/POST /requests` (filtros por estado y hospital, validación con JSON Schema), `PUT /requests/{id}/status` (aceptar y entregar). 11 tests. |
| frontend | `index.html`: panel del Chemcyl (semáforo por provincia y grupo, avisos, demanda real F01). `solicitudes.html`: el hospital pide sangre y ve sus solicitudes. `centro.html`: el centro de la provincia acepta las solicitudes y las marca como entregadas. |
| Docker | PostgreSQL 16 (una base de datos por provincia), 9 APIs y la web. |
| Node-RED, Forecast (IA), Allocate (SO), campañas | Pendiente |

**Qué es real y qué no:** la demanda media diaria de cada provincia sale de datos reales (F01 2025 repartido por
grupo con las donaciones de F16 2025, ver `services/center-api/src/main/resources/data/`). El stock es de ejemplo.

Las decisiones que faltan por tomar en equipo están en [docs/decisiones-pendientes.md](docs/decisiones-pendientes.md).

## Cómo arrancarlo con Docker (recomendado)

Requisito: **Docker Desktop** abierto. Desde la raíz del proyecto:

```powershell
docker compose up -d --build
```

| Servicio | Dirección |
| --- | --- |
| Web: panel del Chemcyl | http://localhost:5500 |
| Web: hospital | http://localhost:5500/solicitudes.html |
| Web: centro de donación | http://localhost:5500/centro.html |
| APIs de las provincias | http://localhost:8101 (Ávila) … http://localhost:8109 (Zamora), por orden alfabético. Swagger en `/swagger-ui.html` |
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
.\mvnw.cmd test
```

## Convenciones

- Código y nombres técnicos en inglés; textos para el usuario y documentación en castellano.
- Cada servicio es independiente y tiene su propia carpeta dentro de `services/`.
- Un cambio en un contrato (`contracts/`) afecta a todos los servicios que lo usan: se revisa en equipo.
