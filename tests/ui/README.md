# Tests de interfaz (Playwright)

Abren la web en un navegador (Chromium) y la usan como lo haría una persona: rellenan el formulario, pulsan los
botones y comprueban lo que sale en pantalla.

| Grupo | Carpeta | Necesita Docker | Qué comprueba |
| --- | --- | --- | --- |
| `simulado` | `simulado/` | No | Las tres pantallas con un Node-RED de mentira (`node-red-simulado.js`). 25 tests. No toca datos |
| `real` | `real/` | Sí, con todo arrancado | El recorrido completo: web → Node-RED → API de Soria → PostgreSQL. 4 tests |

**Ojo con `real`:** cada vez que se pasa deja una solicitud entregada, otra cancelada y otra rechazada en la base de datos de Soria.

## Cómo pasarlos

Requisito: Node.js 20 o superior. En PowerShell usa `npm.cmd` si `npm` da un error de permisos de scripts.

```powershell
cd tests/ui
npm install          # solo la primera vez
npm run setup        # solo la primera vez: descarga el navegador
npm test             # grupo simulado
npm run test:ver     # igual, pero viendo cada paso en una ventana
npm run test:real    # grupo real (antes: docker compose up -d --build)
npm run informe      # abre el informe de la última vez
```
