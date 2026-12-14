# Decisiones pendientes para el equipo

Apuntadas el 13/12/2026 al revisar la arquitectura con la rúbrica de Web Engineering II.
Nada de esto está decidido: son opciones para hablar en equipo.

## Ya decidido

- **Usuario principal: el Chemcyl** (14/12). La pantalla principal es el panel regional; los hospitales piden
  desde una segunda pantalla.
- **Una API por provincia** (14/12): cada nodo es el banco de sangre de los hospitales de una provincia de
  Castilla y León. Esto resuelve el punto 6 (ya no hay Gipuzkoa ni Bizkaia).
- **Respuesta en XML con su XSD.** La rúbrica nombra XML y JSON. `GET /stock` ya responde en XML
  (`Accept: application/xml`) y el XSD está en `contracts/xsd/stock.xsd`. Falta confirmar con la
  profesora si exige los dos formatos.

## Por decidir

1. **DELETE para «entregado».** DELETE significa borrar la solicitud, pero el diagrama dice que queda
   registrada para trazabilidad. Opción: `PUT /requests/{id}` con estado `DELIVERED`, y usar `DELETE`
   para cancelar.
2. **Frontend a través de Node-RED.** Ahora el frontend llama directamente a cada centro y tiene que saber
   sus URLs (y cada API tiene que permitir CORS). Opción: que el frontend solo hable con Node-RED, que hace
   de proxy y conoce los centros por el discovery.
3. **Más peso en Node-RED (nivel 3 de la rúbrica).** El nivel 3 premia que «gran parte de la solución»
   esté en el ESB y usar módulos no vistos en clase. Opciones sin meter lógica de negocio en Node-RED:
   - *Registry*: cada centro se registra en Node-RED al arrancar.
   - Node-RED como proxy del frontend (punto 2).
   - Dashboard de Node-RED para el seguimiento.
   - El aviso por email/Telegram ya cuenta como módulo no visto en clase.
4. **Allocate: ¿dentro de la API Java o como servicio aparte?** Es sobre todo de Sistemas Operativos.
   Desde Web: si va aparte como servicio REST, suma al criterio de «la mayoría de servicios son APIs».
5. **¿Una base de datos por provincia?** Ahora cada provincia tiene la suya dentro del mismo PostgreSQL
   (`bank_avila` … `bank_zamora`). Falta confirmarlo en equipo.

## Preguntas que han salido al montar el código

6. ~~Nombres de los centros~~: resuelto, una API por provincia de Castilla y León.
7. **Umbrales del semáforo.** Ahora: rojo con menos de 3 días de cobertura, naranja de 3 a 5, verde 5 o más
   (`frontend/js/config.js`). Son provisionales: ¿de dónde deberían salir?

## Integración con SO e IA (preguntado el 13/12)

8. **Web en tiempo real con la simulación de SO.** Es posible. Propuesta: la simulación avisa de cada cambio
   (por HTTP a la API o a Node-RED) y la web lo recibe al momento con *Server-Sent Events* (`EventSource` en
   JavaScript, `SseEmitter` en Spring), sin recargar. Alternativas: WebSocket (más complejo) o consultar cada
   pocos segundos (más simple, menos «tiempo real»). Falta saber: qué simula exactamente la parte de SO, en qué
   lenguaje está y si irá en su propio contenedor.
9. **Predicciones de IA guardadas y visibles en la web.** Es posible. Propuesta: el servicio Forecast
   (`GET /forecast`) no escribe en la base de datos directamente; Node-RED (o la API) le pide las predicciones y
   las guarda a través de la API del centro (`POST /forecasts`) en una tabla de PostgreSQL. La web las enseña en
   una sección «Predicción», junto al stock actual. Falta saber con la parte de IA: qué predice (por día o
   semana, por provincia o centro, por grupo y componente) y en qué formato lo devuelve.

## Campañas (14/12)

11. **Campañas de donación.** Lo que sabemos: si la predicción indica que va a faltar sangre en algún sitio,
    HemoNet **propone** una campaña en la web para animar a donar; HemoNet solo la propone (alguien del Chemcyl
    decide lanzarla) y la campaña llega a los donantes **por email**. Por decidir:
    - Qué información lleva una campaña (por ejemplo: provincia, grupo sanguíneo que falta, fechas, mensaje,
      dónde donar).
    - Cuándo se propone (con qué umbral de la predicción) y quién la aprueba.
    - De dónde salen los emails de los donantes (no tenemos datos de donantes; habría que simularlos) y cómo
      se envían (¿Node-RED, que ya tiene nodo de email?).
    - Si se mide el resultado (donaciones después de la campaña).
    En la web hay una pestaña «Campañas» reservada y desactivada hasta decidirlo.

## Pantallas por usuario y solicitudes (14/12)

12. **Qué puede hacer el centro con una solicitud.** Hecho: el centro de la provincia la acepta
    (`PENDING → ASSIGNED`) y la marca como entregada (`ASSIGNED → DELIVERED`) con `PUT /requests/{id}/status`.
    Por decidir: si puede **rechazarla** y si al aceptarla se **descuentan las unidades del stock** (ligado al punto 4, Allocate).
13. **Reparto de la demanda simulada entre hospitales.** Predecimos por provincia; las solicitudes son por hospital
    y su suma por provincia es la demanda real. En la simulación hay que generar las solicitudes de cada hospital
    de forma que sumen la demanda simulada de la provincia. Por decidir: cómo repartirla entre los hospitales de
    una misma provincia (por tamaño del hospital, a partes iguales, con algún dato real…).
