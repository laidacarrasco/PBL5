import { test, expect } from './node-red-simulado.js';

const rows = (page) => page.locator('#requests-table tbody tr');

test('el centro acepta una solicitud y después la marca como entregada', async ({ page, nodeRed }) => {
    const { id } = nodeRed.addRequest('avila');
    await page.goto('/centro.html');

    await page.getByRole('button', { name: 'Aceptar' }).click();
    await expect(rows(page)).toContainText('Aceptada');
    await page.getByRole('button', { name: 'Marcar entregada' }).click();
    await expect(page.locator('#action-msg')).toContainText('entregada');
    await expect(rows(page)).toContainText('No hay solicitudes en este estado'); // ya no está «por atender»

    await page.locator('#status-filter').selectOption('DELIVERED');
    await expect(rows(page)).toContainText('Entregada');
    expect(nodeRed.calls).toEqual([
        { method: 'PUT', path: `/api/centers/avila/requests/${id}/status`, body: { status: 'ASSIGNED' } },
        { method: 'PUT', path: `/api/centers/avila/requests/${id}/status`, body: { status: 'DELIVERED' } },
    ]);
});

test('las urgentes pendientes salen primero', async ({ page, nodeRed }) => {
    nodeRed.addRequest('avila', { hospital: 'Urgente y antigua', urgent: true });
    nodeRed.addRequest('avila', { hospital: 'Normal y reciente' });
    await page.goto('/centro.html');
    await expect(rows(page).first()).toContainText('Urgente y antigua');
    await expect(page.locator('#kpi-pending')).toHaveText('2');
    await expect(page.locator('#kpi-pending-note')).toHaveText('1 urgente');
});

test('si el hospital la canceló antes, el centro ve el motivo (409)', async ({ page, nodeRed }) => {
    nodeRed.addRequest('avila');
    nodeRed.nextError = { status: 409, body: { error: 'La solicitud 1 está en CANCELLED y no puede pasar a ASSIGNED', details: [] } };
    await page.goto('/centro.html');
    await page.getByRole('button', { name: 'Aceptar' }).click();
    await expect(page.locator('#action-msg')).toContainText('no puede pasar a ASSIGNED');
    await expect(page.locator('#action-msg')).toHaveClass(/error/);
});

test('al cambiar de centro, una respuesta lenta del anterior no se mezcla', async ({ page, nodeRed }) => {
    nodeRed.addRequest('avila', { hospital: 'Hospital de Ávila' });
    nodeRed.addRequest('zamora', { hospital: 'Hospital de Zamora' });
    nodeRed.delays.avila = 800;
    const slowAnswer = page.waitForResponse(/centers\/avila\/requests/);
    await page.goto('/centro.html');
    await page.locator('#center-select').selectOption('zamora');
    await expect(rows(page)).toContainText('Hospital de Zamora');
    await (await slowAnswer).finished();
    await page.waitForTimeout(200); // tiempo para que la web pintara la respuesta tardía
    await expect(rows(page)).toContainText('Hospital de Zamora');
});

test('mientras carga el centro nuevo no se puede aceptar nada del anterior', async ({ page, nodeRed }) => {
    nodeRed.addRequest('avila');
    nodeRed.delays.zamora = 1000;
    await page.goto('/centro.html');
    await expect(page.getByRole('button', { name: 'Aceptar' })).toBeVisible();
    await page.locator('#center-select').selectOption('zamora');
    // Sin esperar a Zamora: si el botón de Ávila siguiera ahí, el PUT iría a Zamora con un número de Ávila
    expect(await page.getByRole('button', { name: 'Aceptar' }).count()).toBe(0);
});

test('si no hay sangre suficiente se ve cuánta falta y no se puede aceptar', async ({ page, nodeRed }) => {
    nodeRed.coverage.avila.find((i) => i.component === 'PLASMA' && i.bloodGroup === 'B_NEG').available = 2;
    nodeRed.addRequest('avila', { hospital: 'Pide de más', component: 'PLASMA', bloodGroup: 'B_NEG', quantity: 4 });
    nodeRed.addRequest('avila', { hospital: 'Pide lo justo', component: 'PLASMA', bloodGroup: 'B_NEG', quantity: 2 });
    await page.goto('/centro.html');
    await expect(rows(page).filter({ hasText: 'Pide de más' }).locator('.short')).toHaveText('2 (faltan 2)');
    await expect(rows(page).filter({ hasText: 'Pide de más' }).getByRole('button', { name: 'Aceptar' })).toBeDisabled();
    await expect(rows(page).filter({ hasText: 'Pide lo justo' }).locator('.short')).toHaveCount(0);
    await rows(page).filter({ hasText: 'Pide lo justo' }).getByRole('button', { name: 'Aceptar' }).click();
    await expect(rows(page).filter({ hasText: 'Pide lo justo' })).toContainText('Apartadas');
    await expect(rows(page).filter({ hasText: 'Pide de más' }).locator('.short')).toHaveText('0 (faltan 4)'); // el stock ha bajado
});

test('por atender: urgentes, después por orden de llegada y al final las ya aceptadas', async ({ page, nodeRed }) => {
    nodeRed.addRequest('avila', { hospital: 'H-aceptada', status: 'ASSIGNED' });
    nodeRed.addRequest('avila', { hospital: 'H-primera' });
    nodeRed.addRequest('avila', { hospital: 'H-segunda' });
    nodeRed.addRequest('avila', { hospital: 'H-urgente', urgent: true });
    await page.goto('/centro.html');
    await expect(rows(page).locator('td:nth-child(2)')).toHaveText(['H-urgente', 'H-primera', 'H-segunda', 'H-aceptada']);
});

test('rechazar pide un motivo y lo envía', async ({ page, nodeRed }) => {
    const { id } = nodeRed.addRequest('avila');
    await page.goto('/centro.html');
    const dialog = page.getByRole('dialog');

    await page.getByRole('button', { name: 'Rechazar' }).click();
    await dialog.getByRole('button', { name: 'Rechazar solicitud' }).click();
    await expect(dialog).toBeVisible(); // sin motivo no deja seguir
    await dialog.getByRole('button', { name: 'Volver' }).click();
    await expect(dialog).toBeHidden();
    expect(nodeRed.calls).toEqual([]);

    await page.getByRole('button', { name: 'Rechazar' }).click();
    await dialog.getByLabel('Motivo').fill('Pedido duplicado');
    await dialog.getByRole('button', { name: 'Rechazar solicitud' }).click();
    await expect(page.locator('#action-msg')).toContainText('rechazada');
    expect(nodeRed.calls).toEqual([
        { method: 'PUT', path: `/api/centers/avila/requests/${id}/status`, body: { status: 'REJECTED', reason: 'Pedido duplicado' } },
    ]);
    await page.locator('#status-filter').selectOption('REJECTED');
    await expect(rows(page)).toContainText('Pedido duplicado');
});
