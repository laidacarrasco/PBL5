# Estado de la parte web · qué hay, qué falta y qué se puede mejorar

Actualizado el 16/12/2026. El nivel de cada criterio es una **estimación de Claude** leyendo la rúbrica
técnica; quien lo evalúa es la profesora.

## Resumen en una frase

La web tiene tres pantallas (Hospital, Centro de donación y Panel del Chemcyl) sobre 9 APIs REST, una por
provincia, con PostgreSQL. La web habla con Node-RED (ESB), que conoce los bancos porque se registran solos, y
la simulación de SO puede crear y atender solicitudes de verdad a través de las APIs. Faltan la IA, las campañas y el nivel 4 de Node-RED.

## Por criterio de la rúbrica (Ingeniería Web II)

### 1. Formatos de datos (XML/JSON y esquemas)
- **Hecho:** JSON en todas las APIs; XML en `GET /stock` (`Accept: application/xml`), que Node-RED consume en
  XML y devuelve en JSON (`/api/stock`); objetos Java → JSON/XML con Jackson; validación con JSON Schema
  (`blood-request`, `request-status-update`) y XSD (`stock.xsd`, comprobado en un test).
- **Nivel estimado:** 4 de 4.
- **Mejoras:** validar en Node-RED con los esquemas antes de reenviar; confirmar con la profesora si quiere
  XML en más endpoints.

### 2. Servicios web (GET, POST, PUT, DELETE)
- **Hecho:** GET (`/units`, `/stock`, `/coverage`, `/requests`), POST (`/requests`), PUT
  (`/requests/{id}/status`), DELETE (`/requests/{id}`); registro del ESB con GET/POST/DELETE; los bancos se
  registran por servicio; la simulación de SO se comunica solo por servicios; la API de estado de la simulación.
- **Nivel estimado:** 3 de 4. Para el 4 falta que la **IA sea un servicio** (`forecast-api`) y que las
  predicciones se guarden y lean por API (decisión pendiente 9).
- **Mejoras:** paginación en `/requests`; autenticación por rol (hospital/centro/Chemcyl), ahora cualquiera
  puede usar cualquier pantalla.

### 3. Node-RED como ESB
- **Hecho:** autorregistro de los bancos con latido, descubrimiento (`online`), orquestación de los 9 bancos,
  traducción XML→JSON y proxy: **toda la web pasa por Node-RED**.
- **Nivel estimado:** 3 de 4, cerca del 4.
- **Falta para el 4:** usar módulos no vistos en clase (dashboard, email o Telegram; por ejemplo, el envío de
  campañas por email).
- **Ideas:** enrutar las solicitudes por hospital (el ESB busca la provincia), devolver también XML desde el
  ESB, registrar la simulación de SO y la IA.

## Otros criterios que tocan a la web

| Criterio | Estado |
| --- | --- |
| SO · integrar la simulación | La copia `services/os-simulation` consume las APIs y expone `/status`, `/config`, `/pause` y `/resume` (control en tiempo real). Falta que quien lleva SO lo revise y lo haga suyo. |
| IA · agente como servicio web | Pendiente: `services/forecast-api` es solo un hueco. El panel tiene reservado el sitio de la predicción. |
| Ing. Software · tests | API: 70 tests (MockMvc, MockRestServiceServer, mocks con Mockito y uno de concurrencia), con un 93,9 % de líneas cubiertas (JaCoCo). Simulación: 10. Interfaz: 25 con Node-RED simulado y 4 contra la web real (Playwright). **Falta** medir la cobertura de la simulación y pasar los tests solos en cada cambio (integración continua). |

## Funcionalidad de la web

| Pantalla | Hecho | Falta |
| --- | --- | --- |
| Hospital | Pedir, ver mis solicitudes (se actualizan solas), cancelar las pendientes | Login del hospital (ahora se elige en una lista) |
| Centro de donación | Ver solicitudes de la provincia por urgencia y orden de llegada, ver si hay stock para cada una, aceptar (aparta las bolsas), rechazar con un motivo, marcar entregada, lo más justo del stock | Registrar donaciones (pendiente 24) |
| Panel Chemcyl | Semáforo de las 9 provincias con días y unidades, avisos, histórico real F01, KPI | Predicción de la IA; propuesta de campañas |
| Campañas | Pestaña reservada | Todo (pendiente 11) |

## Qué es real y qué no

- **Real:** la demanda diaria de referencia (F01 2025 × F16 2025), el histórico F01 2018–2025 y los nombres
  de los hospitales (F19).
- **De ejemplo:** el stock de cada banco (`DemoDataLoader`) y las solicitudes de la simulación (el patrón no
  es la demanda real).
- **Provisional:** los umbrales del semáforo (3 y 5 días).

## Mejoras técnicas que se pueden hacer

- Que entre sangre nueva sin reiniciar (necesita la decisión 24).
- Que la web se actualice al momento cuando cambia algo (SSE o WebSocket) en vez de cada 15 s (pendiente 8).
- Quitar el CORS de las APIs (la web ya pasa por Node-RED; solo hace falta si `USE_ESB = false`).
- Un `.env.example` para contraseñas y puertos (ahora `hemonet/hemonet` solo para desarrollo).
- Integración continua (GitHub Actions) que pase los tests en cada cambio.

## Cómo comprobar que todo funciona

1. `docker compose up -d --build` (añade `--profile simulacion` para la simulación).
2. Web: http://localhost:5500 · Node-RED: http://localhost:1880 · bancos registrados: http://localhost:1880/registry
3. Pide desde «Hospital», acéptala desde «Centro de donación» y mira cómo sale en el panel.
4. Tests: `services/center-api` → `mvnw test`; `services/os-simulation` → `mvn test`; `tests/ui` → `npm test`
   (ver [tests/ui/README.md](../tests/ui/README.md)).
