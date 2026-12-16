// Configuración de Node-RED para HemoNet (se monta en /data del contenedor).
// Solo se cambia lo necesario; el resto son los valores por defecto de Node-RED.
module.exports = {
    flowFile: 'flows.json',
    flowFilePretty: true, // flows.json legible: así los cambios se ven bien en git

    uiPort: process.env.PORT || 1880,

    // La web (puerto 5500) llama a Node-RED desde el navegador: hay que permitir CORS.
    httpNodeCors: {
        origin: (process.env.HEMONET_ALLOWED_ORIGINS || 'http://localhost:5500,http://127.0.0.1:5500').split(','),
        methods: 'GET,PUT,POST,DELETE',
    },

    // Sin proyectos ni contraseña: es un entorno de desarrollo local.
    editorTheme: { projects: { enabled: false } },

    logging: { console: { level: 'info', metrics: false, audit: false } },
};
