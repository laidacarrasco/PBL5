// Contra la web de verdad (Docker): web -> Node-RED -> API de Soria -> PostgreSQL.
// Ojo: deja una solicitud entregada, otra cancelada y otra rechazada en la base de datos de Soria.
import { test, expect } from '@playwright/test';

async function order(page, units) {
    await page.goto('/solicitudes.html');
    await page.locator('#hospital-select').selectOption({ label: 'Complejo Asistencial de Soria' });
    await page.getByLabel('Unidades').fill(String(units));
    await page.getByRole('button', { name: 'Enviar solicitud' }).click();
    await expect(page.locator('#form-msg')).toContainText('enviada al banco de sangre de Soria');
    return (await page.locator('#form-msg').textContent()).match(/#(\d+)/)[1];
}

const rowOf = (page, id) => page.locator('#requests-table tbody tr').filter({ has: page.getByRole('cell', { name: id, exact: true }).first() })
    .filter({ hasText: 'Soria' });

test('el panel recibe los 9 bancos a través de Node-RED', async ({ page }) => {
    await page.goto('/');
    await expect(page.locator('#esb-status')).toContainText('9 de 9 bancos');
    await expect(page.locator('#coverage-table tbody .chip')).toHaveCount(72);
});

test('el hospital pide, el centro acepta y entrega', async ({ page }) => {
    const id = await order(page, 2);
    await page.goto('/centro.html');
    await page.locator('#center-select').selectOption('soria');
    await page.locator('#status-filter').selectOption('');
    await rowOf(page, id).getByRole('button', { name: 'Aceptar' }).click();
    await expect(rowOf(page, id)).toContainText('Aceptada');
    await rowOf(page, id).getByRole('button', { name: 'Marcar entregada' }).click();
    await expect(rowOf(page, id)).toContainText('Entregada');
});

test('el hospital pide y cancela', async ({ page }) => {
    const id = await order(page, 1);
    page.once('dialog', (dialog) => dialog.accept());
    await page.locator('#requests-table tbody tr').first().getByRole('button', { name: 'Cancelar' }).click();
    await expect(page.locator('#form-msg')).toHaveText(`Solicitud #${id} cancelada.`);
});

test('el centro rechaza y el hospital ve el motivo', async ({ page }) => {
    const id = await order(page, 1);
    const reason = `Prueba automática ${id}`;
    await page.goto('/centro.html');
    await page.locator('#center-select').selectOption('soria');
    await rowOf(page, id).getByRole('button', { name: 'Rechazar' }).click();
    await page.getByRole('dialog').getByLabel('Motivo').fill(reason);
    await page.getByRole('dialog').getByRole('button', { name: 'Rechazar solicitud' }).click();
    await expect(page.locator('#action-msg')).toContainText('rechazada');

    await page.goto('/solicitudes.html');
    await page.locator('#hospital-select').selectOption({ label: 'Complejo Asistencial de Soria' });
    await expect(page.locator('#requests-table')).toContainText(reason);
});
