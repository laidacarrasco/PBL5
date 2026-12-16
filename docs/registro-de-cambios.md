# Registro de cambios · parte web de HemoNet

Qué se ha hecho, cuándo y por qué. La entrada más reciente va arriba. Cada entrada dice qué decisiones se
tomaron y quién las tomó: **equipo/Eneko** (decidido por vosotros) o **propuesta de Claude (revisar)**
(lo hizo Claude para poder avanzar; está también en [decisiones-pendientes.md](decisiones-pendientes.md)).

Si trabajas con otra IA o a mano, añade tu entrada aquí con la fecha, tu nombre, qué has cambiado, por qué,
los ficheros que has tocado y lo que queda pendiente.

---

## 16/12/2026 (tarde) · El stock se mueve: apartar, entregar, rechazar y caducidad

**Autora: laida** (con Claude).

**Por qué:** se podía pedir, aceptar y entregar sangre sin que cambiara el stock ni el semáforo, se aceptaba sin tener
bolsas y las caducadas contaban como disponibles.

**Decisiones:** propuesta de Claude aceptada por Laida (falta confirmarla con el resto del equipo). Puntos 12 y 20.

1. **Al aceptar se apartan las bolsas** (`RESERVED`), empezando por las que antes caducan, y dejan de contar en
   `/stock` y `/coverage`. **Al entregar** pasan a `DELIVERED`. Si una bolsa apartada caduca mientras espera, se cambia
   por otra; si no hay, 409.
2. **Sin bolsas suficientes no se puede aceptar:** 409 y la solicitud sigue pendiente. Se bloquean las filas, así que dos
   solicitudes a la vez no se llevan la misma bolsa.
3. **Rechazar:** `PENDING → REJECTED` con un motivo obligatorio, que ve el hospital (`rejectionReason`).
4. **Las unidades caducadas no cuentan.** El día de la fecha de caducidad todavía sirven.
5. **El stock de ejemplo se repone al arrancar** cada API, hasta el nivel inicial (`DemoDataLoader`).

**Ojo, cambia un contrato:** `contracts/json-schema/request-status-update.schema.json` admite `REJECTED` y `reason`
(obligatorio al rechazar, no permitido en lo demás). Lo que ya enviaban la web y la simulación sigue valiendo.

**Base de datos:** columnas nuevas `blood_unit.request_id` y `blood_request.rejection_reason`. Las tablas existentes solo
admitían los estados antiguos: `resources/db/postgres-update.sql` lo actualiza en cada arranque, sin borrar datos.

**Ficheros:** en center-api, `StockService`, `BloodRequestService`, `BloodUnitRepository`, `CoverageService`,
`DemoDataLoader`, `BloodRequestController`, entidades, estados y DTO, `application-postgres.yml`; en la web, `centro.html`,
`js/centro.js`, `js/solicitudes.js`, `js/api.js`, `js/dom.js`, `js/format.js`, `css/styles.css`; en os-simulation, solo un mensaje
y un comentario de `com.hemonet.web`. Node-RED no se ha tocado.

**Tests:** center-api 70 (93,9 % de líneas y 92 % de ramas); interfaz 25 simulados y 4 reales; os-simulation 10. Todos pasan.
En Docker, sobre la base de datos que ya existía: 4 solicitudes a la vez por las últimas bolsas (gana una) y la
simulación con una petición por hospital (14 creadas, aceptadas y entregadas, 0 errores).

**Pendiente:** con la simulación encendida nadie repone sangre hasta reiniciar (punto 24, nuevo).

## 16/12/2026 (tarde) · Mejoras de las tres pantallas

**Autora: laida** (con Claude).

**Por qué:** al repasar la web como usuario, el panel prometía una predicción que aún no hay, el centro aceptaba sin
saber si tenía sangre y había textos internos del equipo a la vista. Laida dio el visto bueno a estas mejoras; los
detalles son propuesta de Claude (revisar), punto 23 de decisiones pendientes.

1. **Panel del Chemcyl** (`index.html`, `js/panel.js`, `js/chart.js`):
   - El título es «¿Dónde falta sangre ahora?» hasta que haya predicción.
   - Debajo de los días se ven las unidades: Soria tiene 41,8 días de AB−, pero es una sola bolsa.
   - El gráfico pasa a columnas con el eje desde 0; antes una bajada del 2,2 % parecía un desplome.
   - Lo que es real, de ejemplo y provisional pasa a «Acerca de los datos»; que el stock es de ejemplo sigue arriba.
   - Si no se pueden leer las solicitudes sale «—» en vez de «0». Como mucho se ven 6 avisos urgentes.
2. **Centro de donación** (`centro.html`, `js/centro.js`):
   - Columna «En stock» al lado de lo que se pide, p. ej. «1 (faltan 3)». Solo informa, no impide aceptar.
   - «Por atender» va por urgencia y luego por orden de llegada, como la cola de la simulación de SO.
3. **Hospital** (`js/solicitudes.js`): la lista se actualiza sola cada 15 s.
4. **Listas largas** en las dos pantallas: 20 filas y un botón «Ver más» (`js/dom.js`, `ROWS_PER_PAGE` en `js/config.js`).

También: `css/styles.css` y `js/format.js`. No cambian las APIs, los contratos ni Node-RED.

**Tests:** 7 nuevos de interfaz (23 con Node-RED simulado y 3 contra la web real). Todos pasan.

**Pendiente:** «Ver más» solo limita lo que se enseña; la API sigue mandando todas las solicitudes (falta paginar
`GET /requests`). «En stock» no descuenta lo ya aceptado o entregado (punto 12).

## 16/12/2026 (tarde) · Tests de interfaz, cobertura, mocks y dos fallos corregidos

**Autora: laida** (con Claude).

**Por qué:** en Ingeniería del Software faltaban los tests de interfaz, medir la cobertura y los tests con mocks. Al
revisar el código para escribirlos salieron dos fallos; cada uno tiene un test que fallaba antes del arreglo.

1. **Fallo corregido: aceptar y cancelar a la vez.** Si el centro aceptaba una solicitud en el mismo instante en que
   el hospital la cancelaba, los dos recibían un «OK». Ahora se bloquea la fila mientras se cambia el estado
   (`SELECT ... FOR UPDATE`): el segundo espera, ve el estado nuevo y recibe un 409. No cambian ni los endpoints ni
   las tablas.
   - Ficheros: `BloodRequestRepository` (`findByIdForUpdate`), `BloodRequestService` (`changeStatus` y `cancel`).
   - Test: `BloodRequestConcurrencyTest` (50 rondas con dos hilos).
2. **Fallo corregido: cambiar de centro o de hospital mientras la web carga.** Se podían ver las solicitudes de la
   provincia anterior, y sus botones habrían actuado sobre la provincia nueva. Ahora la tabla se vacía al
   cambiar y se ignoran las respuestas que llegan tarde.
   - Ficheros: `frontend/js/centro.js`, `frontend/js/solicitudes.js`.
   - Tests: 3 de los de interfaz.
3. **Tests con mocks (Mockito):** `BloodRequestServiceTest` (nuevo: las 16 combinaciones de cambio de estado, cancelar,
   filtros) y un test más en `CoverageServiceTest`.
4. **Cobertura con JaCoCo** en `services/center-api/pom.xml`: el informe sale al pasar los tests.
5. **Tests de interfaz con Playwright** en `tests/ui`: 16 con Node-RED simulado y 3 contra la web real.
   `.gitignore`: carpetas que generan Node y Playwright.

**Tests:** center-api 42 (antes 17), con un 91,6 % de líneas y un 88,5 % de ramas cubiertas; os-simulation 10, sin
cambios; interfaz 16 + 3. Todos pasan. Probado también con Docker: 20 intentos de aceptar y cancelar a la vez
en PostgreSQL, siempre con un solo ganador.

**Decisiones:** Playwright en vez de Selenium, la carpeta `tests/ui` y bloquear la fila son propuesta de Claude
(revisar), punto 21 de decisiones pendientes.

**Pendiente:** las unidades caducadas cuentan como disponibles (punto 20, nuevo). No se ha tocado: lo decide el equipo.

## 16/12/2026 · DELETE, simulación de SO conectada, Node-RED y documentación

**Por qué:** seguir con la rúbrica de Ingeniería Web II (faltaban DELETE y Node-RED) y con la integración de la
simulación de SO (rúbrica de SO: «Integration with Other Subsystems»).

1. **DELETE /requests/{id}: el hospital cancela una solicitud pendiente.**
   - Decisión: propuesta de Claude (revisar). La solicitud no se borra: pasa a `CANCELLED` y queda como
     historial. Solo si está `PENDING`; si ya está aceptada o entregada, 409.
   - Ficheros: `BloodRequestService.cancel`, `BloodRequestController` (`@DeleteMapping`), test nuevo en
     `CenterApiTest`, `frontend/solicitudes.html` + `js/solicitudes.js` (botón «Cancelar»), `js/api.js`
     (`cancelRequest`), `centro.html` (filtro «Canceladas por el hospital»), `services/center-api/README.md`.
   - Tests: cancelar una pendiente, no cancelar dos veces y no cancelar una aceptada.
2. **Simulación de SO conectada a la web** (`services/os-simulation`, copia aparte; decisión de Eneko).
   - Copia del código de SO del 14/12 sin cambios en las clases originales (sus 6 tests pasan).
   - Nuevo paquete `com.hemonet.web`: hilos de hospital que piden por `POST /requests`, el `Allocator` que
     acepta con `PUT …/status` si hay stock en la web (`GET /coverage`), y el hilo `Transport` que la marca
     como entregada. Usa la `RequestQueue` original (prioridad + monitor).
   - API de estado y control en el puerto 8090 (`/status`, `/config`, `/pause`, `/resume`).
   - 4 tests nuevos contra un banco falso; probada también contra la API real (14 solicitudes creadas,
     aceptadas y entregadas, 0 errores).
   - `pom.xml`: se arregla la clase principal del `.jar` (apuntaba a una clase que no existe).
   - Decisiones (propuesta de Claude, revisar): sin stock la solicitud queda pendiente para el centro;
     no se usa el inventario en memoria original; arranca solo con el perfil `simulacion`.
3. **Node-RED como ESB y la web pasa por él** (`integration/node-red`).
   - Cada banco se registra solo en Node-RED al arrancar y cada 30 s (`config/RegistryClient` + `@EnableScheduling`,
     variables `HEMONET_REGISTRY_URL` y `HEMONET_CENTER_URL`); Node-RED da por caído un banco sin latido en 90 s.
   - Flujo «HemoNet ESB»: registro (POST/GET/DELETE `/registry`), orquestación (`/api/coverage`, `/api/requests`),
     traducción XML→JSON (`/api/stock` pide el stock en XML y lo devuelve en JSON) y proxy
     (`/api/centers/{id}/...` para pedir, aceptar, entregar y cancelar).
   - Web: `frontend/js/config.js` tiene `USE_ESB = true` y `ESB_URL`; `js/api.js` recibe la provincia y decide si
     va por Node-RED o directa; el panel muestra si los datos vienen por Node-RED y cuántos bancos responden; al
     cancelar se pide confirmación.
   - Docker: servicio `nodered` (imagen oficial, carpeta montada en `/data`, CORS en `settings.js`).
   - Tests: `RegistryClientTest` (3). La API queda en 17 tests. Probado de punta a punta: registro de los bancos,
     panel por Node-RED, pedir, cancelar y aceptar desde la web a través del proxy.
   - Decisión: propuesta de Claude (revisar). Resuelve el punto 2 de decisiones pendientes (la web pasa por
     Node-RED), con `USE_ESB = false` para volver atrás.
   - Nota: esta mañana se hicieron dos versiones de Node-RED en paralelo (una en el portátil y otra aparte).
     **Se queda la del portátil**, porque la web ya la usa y los bancos se registran solos. De la otra se
     descartan el registro escrito a mano y la comprobación de salud; quedan como ideas en estado-del-proyecto.md
     el enrutado por hospital y la traducción JSON→XML.
4. **Docker Compose:** servicios nuevos `nodered` (puerto 1880) y `os-simulation` (puerto 8090, perfil
   `simulacion`).
5. **Documentación:** este registro, [estado-del-proyecto.md](estado-del-proyecto.md) (hecho, falta y
   mejoras por criterio de la rúbrica), README de Node-RED y de la simulación, y decisiones-pendientes
   actualizado (puntos 1, 2, 3 y 12; nuevos 15–19).

## 14/12/2026 (tarde) · Pantallas separadas por usuario

**Por qué:** Eneko vio que en una misma pantalla se pedía y se mostraba todo a la vez, sin un usuario claro.

- Decisión (Eneko): tres pantallas, una por usuario: Hospital, Centro de donación y Panel regional (Chemcyl).
- Nuevo `PUT /requests/{id}/status` (`PENDING→ASSIGNED→DELIVERED`, 409 para cualquier otro cambio), con su
  JSON Schema `contracts/json-schema/request-status-update.schema.json` y `ConflictException` → 409.
- Nueva pantalla `frontend/centro.html` + `js/centro.js`: solicitudes de la provincia (primero las urgentes),
  botones «Aceptar» y «Marcar entregada», KPI y lo más justo del stock.
- La pestaña «Solicitudes de hospitales» pasa a llamarse «Hospital». El estado `ASSIGNED` se muestra como «Aceptada».
- Conceptos aclarados con Eneko: se predice por provincia; las solicitudes son por hospital y su suma es la
  demanda real. Pendiente: cómo repartir la demanda simulada entre hospitales (punto 13).
- Revisión del código de SO (solo lectura) y decisión de Eneko: **manda la base de datos de la web**.

## 14/12/2026 (mañana) · Rediseño para Castilla y León

**Por qué:** Eneko vio que la web no iba en la dirección correcta: no parecía HemoNet, no era de CyL y no tenía
un usuario definido.

- Decisiones (Eneko): el usuario principal es el Chemcyl; una API por provincia (9).
- `docker-compose.yml`: 9 instancias de la misma imagen (`bank-avila` … `bank-zamora`, puertos 8101–8109),
  una base de datos por provincia en PostgreSQL 16, la web en el 5500.
- API: `GET /coverage` (días de cobertura por grupo y componente) con la demanda de referencia **real**
  (F01 2025 × reparto por grupo F16 2025 / 365) en `data/demanda-referencia-2025.csv`; filtros en
  `GET /requests`; stock de ejemplo determinista (`DemoDataLoader`).
- Web: panel regional (semáforo provincia × grupo, avisos, histórico real F01 2018–2025, hueco para la
  predicción) y pantalla de solicitudes con los hospitales de F19.
- Se eliminan los centros de prueba de Gipuzkoa y Bizkaia.

## 13/12/2026 · Primera versión

- Estructura de carpetas tipo empresa (`contracts/`, `services/`, `integration/`, `frontend/`, `infra/`, `docs/`).
- `center-api` en Java 17 + Spring Boot: unidades, stock en JSON y XML (validado con XSD), solicitudes con
  JSON Schema, errores con formato común, Swagger.
- Frontend en HTML, CSS y JS sin frameworks.
- Docker: PostgreSQL + APIs + nginx para la web.
- Decisiones de Eneko: se acepta XML + XSD; Node-RED se deja para más adelante; lo demás, a decisiones pendientes.
