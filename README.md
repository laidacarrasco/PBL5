# HemoNet

Red regional de bancos de sangre con predicción de desabastecimiento — PBL5, Mondragon Unibertsitatea 2026-27.

## Estructura

```
hemonet/
├── services/
│   ├── api/          # API REST de cada centro (Spring Boot, Java 17)
│   └── forecast/     # Microservicio de IA (Python/FastAPI) — de momento devuelve datos mock
├── schemas/          # JSON Schemas de las entidades (contrato de la API)
├── nodered/          # Flujos de Node-RED (orquestación entre centros)
├── docs/             # Arquitectura y documentación
└── docker-compose.yml
```

## Arrancar en local

### Solo la API (sin Docker)
Requisitos: JDK 17+ y Maven (o abrir `services/api` en IntelliJ/Eclipse como proyecto Maven).

```bash
cd services/api
mvn spring-boot:run     # usa una BD H2 en memoria
mvn test                # tests
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health
- Consola H2: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:hemonet`, user `sa`)

Al arrancar con la BD vacía se cargan datos ficticios de demo (30 unidades y 5 solicitudes). Los tests no los usan.

| Variable de entorno | Por defecto | Qué hace |
|---|---|---|
| `HEMONET_DEMO_DATA` | `true` | `false` para arrancar sin datos de demo |
| `HEMONET_CORS_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Orígenes del frontend permitidos (CORS) |

### Todo el sistema (Docker)
```bash
cp .env.example .env
docker compose up --build
```

| Servicio | URL |
|---|---|
| Centro Gipuzkoa | http://localhost:8081/swagger-ui.html |
| Centro Bizkaia | http://localhost:8082/swagger-ui.html |
| Forecast (mock) | http://localhost:8000/docs |
| Node-RED | http://localhost:1880 |

Los dos centros comparten BD, así que solo Gipuzkoa carga los datos de demo, y solo si la BD está vacía.
Para volver a empezar: `docker compose down -v` (borra la BD). También hace falta si cambias `DB_USER` o
`DB_PASSWORD` después del primer arranque, porque PostgreSQL solo los lee al crear la BD.

## Endpoints (API centro)

| Método | Ruta | Qué hace |
|---|---|---|
| POST | `/units` | Registra una unidad de sangre |
| GET | `/units`, `/units/{id}` | Lista / detalle de unidades |
| GET | `/stock?group=&component=&location=` | Unidades disponibles agrupadas (discovery para Node-RED) |
| POST | `/requests` | Un hospital solicita unidades |
| GET | `/requests?status=&hospital=`, `/requests/{id}` | Lista (filtros opcionales) / detalle de solicitudes |
| PUT | `/requests/{id}` | Asigna o reasigna el centro que sirve la solicitud. 409 si está `DELIVERED` o `CANCELLED` |
| DELETE | `/requests/{id}` | Cierra la solicitud como entregada (no se borra: trazabilidad). 409 si no está `ASSIGNED` |

Los bodies de `POST /units` y `POST /requests` se validan contra los JSON Schemas. Si cambias un fichero de `schemas/`,
copia el cambio a `services/api/src/main/resources/schemas/` (un test comprueba que son iguales).

Todos los errores tienen el mismo formato (`details` solo se rellena en errores de validación):

```json
{
  "timestamp": "2026-12-08T20:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request body does not match the JSON Schema",
  "path": "/requests",
  "details": [{ "field": "quantity", "message": "must have a minimum value of 1" }]
}
```

Forecast: `GET /forecast?province=Gipuzkoa&group=O_NEG&weeks=4`

## Cómo trabajamos con Git

- `main`: lo que se entrega. Protegida, solo por PR.
- `develop`: integración. Protegida, solo por PR con 1 review.
- `feature/<issue>-<descripcion>`: una rama por tarea, sale de `develop`.
- Commits: `feat: ...`, `fix: ...`, `docs: ...`, `test: ...`, `refactor: ...`
- Nunca subir `.env` ni contraseñas.
