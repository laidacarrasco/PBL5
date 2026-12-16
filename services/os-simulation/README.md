# os-simulation · simulación de SO conectada a la web

**Es una copia** del código de SO (`C:\Uni\Ano3\1-cuatri\PBL\OS\Os-Hemonet\hemonet-level1`, 14/12/2026)
con una parte nueva para que hable con la web. **La carpeta original de SO no se ha tocado.**

- Las clases originales (`com.hemonet.*`: `RequestQueue`, `HospitalRequest`, `CentralInventory`, `HospitalFridge`…)
  están igual y sus 6 tests siguen pasando.
- Lo nuevo está en `com.hemonet.web`:

| Clase | Para qué |
| --- | --- |
| `ConnectedSimulationMain` | Arranca la simulación conectada: un hilo por hospital de CyL, el hilo `Allocator` y un hilo `Transport` |
| `CylHospital` | Los 14 hospitales y su provincia (mismos nombres que la web) |
| `WebHospitalRequest` | La `HospitalRequest` original + el id de la web y la provincia, para usar la `RequestQueue` original sin cambiarla |
| `WebApiClient` | Llamadas HTTP a la API de cada provincia (`HttpClient` de Java, sin librerías) |
| `SimulationState` | Contadores y parámetros compartidos entre hilos (atómicos / `volatile`) |
| `StatusServer` | API para ver y controlar la simulación mientras corre |
| `SimulationConfig` | Parámetros por variables de entorno |

## Qué hace

**La base de datos de la web es la que manda** (decisión del 14/12): la simulación no guarda stock propio.

1. Cada **hilo de hospital** crea su solicitud en la API de su provincia (`POST /requests`) y la mete en la
   `RequestQueue` (prioridad URGENT > ROUTINE, y por orden de llegada). El patrón de grupo, componente y
   prioridad es el mismo que en la simulación original (`createRequestForStep`).
2. El **Allocator** saca la petición más prioritaria, espera a que tenga `SIM_ALLOCATOR_DELAY_SECONDS`
   (para que se vea «Pendiente» en la web), mira el stock en la web (`GET /coverage`) y, si hay, la acepta
   (`PUT /requests/{id}/status` → `ASSIGNED`). Si no hay stock, la deja pendiente para que la atienda el centro.
   Si una persona ya la aceptó o la canceló desde la web (409), no hace nada.
3. El hilo **Transport** la marca como entregada pasados `SIM_DELIVERY_SECONDS` (`DELIVERED`).

**Ojo:** el volumen y el patrón de peticiones **no son la demanda real**. Repartir la demanda de cada provincia
entre sus hospitales está pendiente de decidir (docs/decisiones-pendientes.md, punto 13). Cada entrega sí
descuenta stock, y solo se repone al reiniciar las APIs (punto 24).

## API de estado y control (puerto 8090)

| Método | Ruta | Qué hace |
| --- | --- | --- |
| GET | `/status` | Contadores (creadas, aceptadas, entregadas, sin stock, errores…) y parámetros actuales |
| PUT | `/config` | Cambia parámetros en marcha: `{"requestEverySeconds":30,"allocatorDelaySeconds":5,"deliverySeconds":10}` |
| POST | `/pause` · `/resume` | Los hospitales dejan de pedir o vuelven a pedir |

## Variables de entorno

| Variable | Por defecto | Qué es |
| --- | --- | --- |
| `SIM_BANK_URL_PATTERN` | `http://localhost:{port}` | URL de cada banco; en Docker `http://bank-{id}:8080` |
| `SIM_REQUEST_EVERY_SECONDS` | 60 | Cada cuánto pide cada hospital |
| `SIM_ALLOCATOR_DELAY_SECONDS` | 15 | Antigüedad mínima antes de atender una petición |
| `SIM_DELIVERY_SECONDS` | 30 | De «Aceptada» a «Entregada» |
| `SIM_REQUESTS_PER_HOSPITAL` | 0 | Peticiones por hospital (0 = sin fin) |
| `SIM_STATUS_PORT` | 8090 | Puerto de la API de estado |

## Cómo arrancarla

Con Docker, junto con la web: `docker compose --profile simulacion up -d --build` (sin el perfil no arranca).

Sin Docker (Java 25, como el proyecto original), con las APIs ya arrancadas:

```powershell
mvn package
java -jar target/os-simulation.jar
```

Tests: `mvn test` → 6 tests originales + 4 nuevos (`ConnectedSimulationTest`, contra un banco falso en local).

## Cambios respecto al original

- `pom.xml`: `artifactId` = `hemonet-os-simulation`; la clase principal del `.jar` era
  `hemonet.allocate.HemoNetAllocateMain`, que no existe, y ahora es `com.hemonet.web.ConnectedSimulationMain`;
  se activa `maven-jar-plugin` y `finalName` = `os-simulation`.
- Clases nuevas en `com.hemonet.web` y su test. Nada más.
