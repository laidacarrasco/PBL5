import { test, expect } from './node-red-simulado.js';

const rows = (page) => page.locator('#requests-table tbody tr');

test('el hospital pide sangre y ve su solicitud como pendiente', async ({ page, nodeRed }) => {
    await page.goto('/solicitudes.html');
    await page.locator('#hospital-select').selectOption({ label: 'Hospital El Bierzo' });
    await page.getByLabel('Grupo').selectOption('AB_NEG');
    await page.getByLabel('Componente').selectOption('PLASMA');
    await page.getByLabel('Unidades').fill('3');
    await page.getByLabel('Urgente').check();
    await page.getByRole('button', { name: 'Enviar solicitud' }).click();

    await expect(page.locator('#form-msg')).toContainText('enviada al banco de sangre de León');
    await expect(rows(page)).toHaveCount(1);
    await expect(rows(page)).toContainText('Pendiente');
    // Lo que sale de la web cumple contracts/json-schema/blood-request.schema.json y va a la provincia correcta
    expect(nodeRed.calls).toEqual([{
        method: 'POST', path: '/api/centers/leon/requests',
        body: { hospital: 'Hospital El Bierzo', bloodGroup: 'AB_NEG', component: 'PLASMA', quantity: 3, urgent: true },
    }]);
});

test('si la API rechaza la solicitud se enseña el motivo', async ({ page, nodeRed }) => {
    nodeRed.nextError = { status: 400, body: { error: 'La solicitud no cumple el contrato', details: ['quantity: máximo 50'] } };
    await page.goto('/solicitudes.html');
    await page.getByRole('button', { name: 'Enviar solicitud' }).click();
    await expect(page.locator('#form-msg')).toHaveText('La solicitud no cumple el contrato: quantity: máximo 50');
    await expect(page.locator('#form-msg')).toHaveClass(/error/);
});

test('cancelar pide confirmación y la solicitud queda como cancelada', async ({ page, nodeRed }) => {
    nodeRed.addRequest('avila', { hospital: 'Complejo Asistencial de Ávila' });
    await page.goto('/solicitudes.html');

    page.once('dialog', (dialog) => dialog.dismiss());
    await page.getByRole('button', { name: 'Cancelar' }).click();
    expect(nodeRed.calls).toEqual([]); // ha dicho que no: no se envía nada

    page.once('dialog', (dialog) => dialog.accept());
    await page.getByRole('button', { name: 'Cancelar' }).click();
    await expect(rows(page)).toContainText('Cancelada');
    await expect(page.getByRole('button', { name: 'Cancelar' })).toHaveCount(0);
});

test('una solicitud aceptada ya no se puede cancelar', async ({ page, nodeRed }) => {
    nodeRed.addRequest('avila', { hospital: 'Complejo Asistencial de Ávila', status: 'ASSIGNED' });
    await page.goto('/solicitudes.html');
    await expect(rows(page)).toContainText('Aceptada');
    await expect(page.getByRole('button', { name: 'Cancelar' })).toHaveCount(0);
});

test('al cambiar de hospital, una respuesta lenta del anterior no se mezcla', async ({ page, nodeRed }) => {
    nodeRed.addRequest('avila', { hospital: 'Complejo Asistencial de Ávila', quantity: 11 });
    nodeRed.addRequest('soria', { hospital: 'Complejo Asistencial de Soria', quantity: 22 });
    nodeRed.delays.avila = 800;
    const slowAnswer = page.waitForResponse(/centers\/avila\/requests/);
    await page.goto('/solicitudes.html');
    await page.locator('#hospital-select').selectOption({ label: 'Complejo Asistencial de Soria' });
    await expect(rows(page)).toContainText('22');
    await (await slowAnswer).finished();
    await page.waitForTimeout(200); // tiempo para que la web pintara la respuesta tardía
    await expect(rows(page)).toContainText('22');
});

test('el hospital se entera solo de que le han aceptado la solicitud', async ({ page, nodeRed }) => {
    await page.clock.install(); // reloj simulado: no hay que esperar 15 s de verdad
    const request = nodeRed.addRequest('avila', { hospital: 'Complejo Asistencial de Ávila' });
    await page.goto('/solicitudes.html');
    await expect(rows(page)).toContainText('Pendiente');
    request.status = 'ASSIGNED';
    await page.clock.runFor(16_000);
    await expect(rows(page)).toContainText('Aceptada');
});

test('las listas largas se ven de 20 en 20', async ({ page, nodeRed }) => {
    for (let i = 0; i < 25; i++) nodeRed.addRequest('avila', { hospital: 'Complejo Asistencial de Ávila' });
    await page.goto('/solicitudes.html');
    await expect(rows(page)).toHaveCount(21); // 20 solicitudes y la fila del botón
    await page.getByRole('button', { name: 'Ver más (quedan 5)' }).click();
    await expect(rows(page)).toHaveCount(25);
});

test('si el centro la rechaza, el hospital ve el motivo', async ({ page, nodeRed }) => {
    nodeRed.addRequest('avila', { hospital: 'Complejo Asistencial de Ávila', status: 'REJECTED', rejectionReason: 'Pedido duplicado' });
    await page.goto('/solicitudes.html');
    await expect(rows(page)).toContainText('Rechazada');
    await expect(rows(page)).toContainText('Pedido duplicado');
    await expect(page.getByRole('button', { name: 'Cancelar' })).toHaveCount(0);
});
