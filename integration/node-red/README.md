# Node-RED · bus de integración (ESB) de HemoNet

**La web solo habla con Node-RED**, y Node-RED habla con los 9 bancos de sangre. Node-RED sabe qué bancos hay
porque cada uno se registra solo (registro + descubrimiento), junta en una respuesta lo de toda CyL
(orquestación), reenvía las peticiones al banco de cada provincia (proxy) y traduce XML a JSON.

- Editor: http://localhost:1880 (pestaña «HemoNet ESB»)
- Esta carpeta se monta como `/data` del contenedor (`docker-compose.yml`): **lo que guardes en el editor
  (Deploy) se escribe en `flows.json` de esta carpeta** y queda versionado. `settings.js` también es nuestro.
  Los ficheros que crea Node-RED (`.config.*`, `node_modules/`…) están en `.gitignore`.
- Para volver a que la web llame directamente a cada banco: `USE_ESB = false` en `frontend/js/config.js`.

## Endpoints

| Método | Ruta | Qué hace |
| --- | --- | --- |
| POST | `/registry` | Alta o latido de un banco: `{id, name, province, url}`. Lo envía cada `center-api` al arrancar y cada 30 s (`RegistryClient`). 400 si faltan campos |
| GET | `/registry` | Descubrimiento: bancos registrados, con `online` = latido en los últimos 90 s |
| DELETE | `/registry/{id}` | Da de baja un banco (204; 404 si no existe) |
| GET | `/api/coverage` | Orquestación: pide `/coverage` a todos los bancos vivos y devuelve `{centers:[{id, online, coverage, error}]}` |
| GET | `/api/requests?status=` | Orquestación: todas las solicitudes de CyL en una lista, con su provincia; `unavailable` = bancos que no respondieron |
| GET | `/api/stock` | Traducción de formato: pide `/stock` a cada banco **en XML** (`stock.xsd`) y lo devuelve en JSON |
| GET/POST | `/api/centers/{id}/requests` | Proxy a `GET/POST /requests` del banco `{id}` |
| PUT | `/api/centers/{id}/requests/{rid}/status` | Proxy para aceptar o entregar |
| DELETE | `/api/centers/{id}/requests/{rid}` | Proxy para cancelar |
| GET | `/api/centers/{id}/coverage` | Proxy a `/coverage` |

Si un banco no está registrado: 404. Si no hay ninguno: 503. Si un banco no responde, la orquestación sigue
con los demás y lo marca como caído.

CORS: `settings.js` permite llamadas desde `http://localhost:5500` (variable `HEMONET_ALLOWED_ORIGINS`).

## Pendiente / mejoras

- Nivel 4 de la rúbrica: módulos no vistos en clase (dashboard, email o Telegram; por ejemplo, el envío de
  las campañas por email cuando se decidan).
- Registrar también la simulación de SO y, cuando exista, el servicio de la IA.
- La simulación de SO llama directamente a los bancos; podría pasar por `/api/centers/...`.
