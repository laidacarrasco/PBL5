# HemoNet — Arquitectura (borrador)

```
          Frontend (vista regional del stock)
                       │
                Node-RED (ESB)
   discovery: GET /stock en cada centro · orchestration: decide reparto
      │                 │                     │
 API centro ×N      Forecast (IA)        Allocate (OS)
 Spring Boot        Python/FastAPI       reserva sin condiciones de carrera
      │
  PostgreSQL
```

| Servicio | Tecnología | Puerto local | Responsable |
|---|---|---|---|
| API centro Gipuzkoa | Spring Boot (Java 17) | 8081 | Web |
| API centro Bizkaia | Spring Boot (Java 17) | 8082 | Web |
| Forecast | FastAPI (Python) | 8000 | IA |
| Node-RED | Node-RED | 1880 | Web |
| BD | PostgreSQL 16 | 5432 | Web |

Regla: la lógica de negocio va en las APIs; Node-RED solo orquesta.
