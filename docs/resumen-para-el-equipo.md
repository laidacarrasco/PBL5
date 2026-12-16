# HemoNet web · Qué ha cambiado en la rama `laida-ona`

16/12/2026 · Laida

La web ya reacciona a lo que se hace en ella: al aceptar una solicitud se apartan las bolsas, el stock baja y el
semáforo cambia. Además hay dos fallos corregidos, pantallas más claras y los tests que faltaban.

**Necesito que hagas dos cosas:** leer «Qué te puede afectar» antes de mezclar tu código, y decirme si estás de acuerdo
con «Decisiones por confirmar».

## Qué te puede afectar

1. **Ha cambiado un contrato común:** `contracts/json-schema/request-status-update.schema.json`. Ahora
   `PUT /requests/{id}/status` también admite `{"status": "REJECTED", "reason": "..."}`. El motivo es obligatorio al
   rechazar y no se permite en los demás cambios. Lo que ya se enviaba (`ASSIGNED`, `DELIVERED`) sigue valiendo.
2. **Aceptar puede dar 409 por falta de sangre,** no solo porque la solicitud ya esté atendida.
3. **`/stock` y `/coverage` cuentan menos bolsas:** ya no incluyen las apartadas ni las caducadas.
4. **La base de datos se actualiza sola** al arrancar, sin borrar nada. Pero si después vuelves a la rama `web`, el código
   antiguo no conoce los estados nuevos, y los listados `/requests` y `/units` pueden fallar si ya hay solicitudes
   rechazadas o bolsas entregadas.
5. **No se ha tocado** `flows.json` de Node-RED ni las clases originales de SO (`com.hemonet.*`). En
   `com.hemonet.web` solo cambian un mensaje y un comentario.

## Qué se ha hecho

**El stock se mueve**
- Al aceptar se apartan las bolsas, primero las que antes caducan. Al entregar, salen del stock.
- Si no hay bolsas suficientes, no se puede aceptar y la solicitud sigue pendiente.
- El centro puede rechazar una solicitud pendiente con un motivo, que ve el hospital.
- La sangre caducada no cuenta. El stock de ejemplo se repone cada vez que arrancan las APIs.

**Dos fallos corregidos**
- Si el centro aceptaba justo cuando el hospital cancelaba, los dos recibían un «OK». Ahora solo gana uno.
- Al cambiar de centro o de hospital se veían un momento las solicitudes de la provincia anterior, y los botones habrían
  actuado sobre la nueva.

**Pantallas**
- **Panel del Chemcyl:** unidades debajo de los días, gráfico con el eje desde 0 y un apartado «Acerca de los datos».
- **Centro:** columna «En stock», y solicitudes por urgencia y orden de llegada.
- **Hospital:** la lista se actualiza sola cada 15 segundos.

**Tests:** todos pasan.

| Parte | Antes | Ahora |
| --- | --- | --- |
| API (`center-api`) | 17 | 70, con mocks y un 93,9 % de líneas cubiertas (JaCoCo) |
| Interfaz (Playwright) | 0 | 29: 25 sin Docker y 4 contra la web real |
| Simulación de SO | 10 | 10 |

## Cómo probarlo

Con Docker Desktop abierto y tus cambios guardados en un commit:

```powershell
git fetch
git switch laida-ona
docker compose up -d --build
```

1. En http://localhost:5500 apunta las unidades de O+ de Zamora (hematíes).
2. En http://localhost:5500/solicitudes.html elige el hospital de Zamora y pide 2 de O+ de hematíes.
3. En http://localhost:5500/centro.html elige Zamora y acéptala. En el panel habrá 2 unidades menos.
4. Pide 50 de AB−: «Aceptar» sale en gris. Recházala con un motivo y míralo en la pantalla del hospital.

Los tests de la API se pasan con `.\mvnw.cmd test` en `services/center-api`. Los de interfaz se explican en
[tests/ui/README.md](../tests/ui/README.md).

## Decisiones por confirmar

Las propuso Claude y yo las he aceptado, pero faltáis los demás:

- Las bolsas se apartan **al aceptar**, no al entregar.
- Sin sangre suficiente **no se puede aceptar**.
- Solo se puede rechazar una solicitud **pendiente**; una aceptada ya no se rechaza ni se cancela.
- El stock de ejemplo se repone al arrancar.

## Lo que falta

| Qué | Qué lo frena |
| --- | --- |
| Que entre sangre nueva sin reiniciar. Con la simulación encendida se gastan hasta 840 bolsas por hora y hay unas 1.600 | Hablarlo con quien lleva SO (punto 24) |
| Login y permisos: ahora cualquiera puede usar cualquier pantalla | Elegir cómo hacerlo (punto 22) |
| Email desde Node-RED cuando un grupo entra en rojo | Acordar quién edita `flows.json` |
| Campañas | Definirlas (punto 11) |
| Predicción | El modelo de IA aún no está hecho (punto 9) |

Los puntos están en [decisiones-pendientes.md](decisiones-pendientes.md), y el detalle de cada cambio con sus ficheros, en
[registro-de-cambios.md](registro-de-cambios.md).
