import { defineConfig } from '@playwright/test';

export default defineConfig({
    reporter: [['list'], ['html', { open: 'never' }]],
    use: {
        baseURL: 'http://localhost:5500',
        locale: 'es-ES',
        timezoneId: 'Europe/Madrid',
        screenshot: 'only-on-failure',
        trace: 'retain-on-failure',
    },
    projects: [
        // Con Node-RED simulado: no hace falta Docker y no se tocan datos
        { name: 'simulado', testDir: './simulado' },
        // Contra la web de verdad (docker compose up): crea solicitudes en la base de datos
        { name: 'real', testDir: './real' },
    ],
});
