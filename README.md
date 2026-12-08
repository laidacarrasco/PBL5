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

## Endpoints (API centro)

| Método | Ruta | Qué hace |
|---|---|---|
| POST | `/units` | Registra una unidad de sangre |
| GET | `/units`, `/units/{id}` | Lista / detalle de unidades |
| GET | `/stock?group=&component=&location=` | Unidades disponibles agrupadas (discovery para Node-RED) |
| POST | `/requests` | Un hospital solicita unidades |
| GET | `/requests`, `/requests/{id}` | Lista / detalle de solicitudes |
| PUT | `/requests/{id}` | Asigna o reasigna el centro que sirve la solicitud |
| DELETE | `/requests/{id}` | Cierra la solicitud como entregada (no se borra: trazabilidad) |

Forecast: `GET /forecast?province=Gipuzkoa&group=O_NEG&weeks=4`

## Cómo trabajamos con Git

- `main`: lo que se entrega. Protegida, solo por PR.
- `develop`: integración. Protegida, solo por PR con 1 review.
- `feature/<issue>-<descripcion>`: una rama por tarea, sale de `develop`.
- Commits: `feat: ...`, `fix: ...`, `docs: ...`, `test: ...`, `refactor: ...`
- Nunca subir `.env` ni contraseñas.
