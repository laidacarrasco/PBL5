import { test, expect } from './node-red-simulado.js';

const rowOf = (page, province) => page.locator('#coverage-table tbody tr').filter({ has: page.getByRole('rowheader', { name: province }) });

test('el semáforo enseña las 9 provincias con sus 8 grupos', async ({ page }) => {
    await page.goto('/');
    await expect(page.locator('#coverage-table tbody tr')).toHaveCount(9);
    await expect(page.locator('#coverage-table tbody .chip')).toHaveCount(9 * 8);
    await expect(page.locator('#esb-status')).toContainText('9 de 9 bancos');
});

test('el color cambia justo en los umbrales de config.js', async ({ page, nodeRed }) => {
    // Los umbrales son provisionales: se leen de la web para no romper el test si el equipo los cambia
    await page.goto('/');
    const { red, orange } = await page.evaluate(async () => {
        const config = await import('/js/config.js');
        return { red: config.RED_BELOW_DAYS, orange: config.ORANGE_BELOW_DAYS };
    });
    nodeRed.setCoverage('soria', 'HEMATIES', 'O_NEG', red - 0.1);
    nodeRed.setCoverage('soria', 'HEMATIES', 'O_POS', red);
    nodeRed.setCoverage('soria', 'HEMATIES', 'A_NEG', orange - 0.1);
    nodeRed.setCoverage('soria', 'HEMATIES', 'A_POS', orange);
    await page.reload();

    const chips = rowOf(page, 'Soria').locator('.chip');
    await expect(chips.nth(0)).toHaveClass('chip red');
    await expect(chips.nth(1)).toHaveClass('chip orange');
    await expect(chips.nth(2)).toHaveClass('chip orange');
    await expect(chips.nth(3)).toHaveClass('chip green');
    await expect(page.locator('#kpi-red')).toHaveText('1 de 72');
    await expect(page.locator('#alerts')).toContainText('Soria · O−');
});

test('al cambiar de componente cambia el semáforo', async ({ page, nodeRed }) => {
    nodeRed.setCoverage('leon', 'PLAQUETAS', 'B_NEG', 0.5);
    await page.goto('/');
    await expect(page.locator('#kpi-red')).toHaveText('0 de 72');
    await page.getByLabel('Componente').selectOption('PLAQUETAS');
    await expect(page.locator('#kpi-red')).toHaveText('1 de 72');
    await expect(page.locator('#kpi-group')).toHaveText('B−');
});

test('si un banco no responde se avisa y los demás se siguen viendo', async ({ page, nodeRed }) => {
    nodeRed.offline.add('zamora');
    await page.goto('/');
    await expect(rowOf(page, 'Zamora')).toContainText('Sin conexión con el banco de sangre');
    await expect(rowOf(page, 'Ávila').locator('.chip')).toHaveCount(8);
    await expect(page.locator('#esb-status')).toContainText('8 de 9 bancos');
});

test('si Node-RED está caído el panel lo dice', async ({ page, nodeRed }) => {
    nodeRed.down = true;
    await page.goto('/');
    await expect(page.locator('#esb-status')).toContainText('Node-RED no responde');
    // Sin datos no se puede decir que haya 0 solicitudes
    await expect(page.locator('#kpi-pending')).toHaveText('—');
});

test('debajo de los días se ven las unidades que hay', async ({ page, nodeRed }) => {
    nodeRed.coverage.soria.find((i) => i.component === 'HEMATIES' && i.bloodGroup === 'AB_NEG').available = 1;
    await page.goto('/');
    await expect(rowOf(page, 'Soria').locator('.units').nth(6)).toHaveText('1 ud.');
});

test('el gráfico empieza en 0 y la altura de las columnas es proporcional', async ({ page }) => {
    await page.goto('/');
    const columns = page.locator('#history-chart .column');
    await expect(columns).toHaveCount(8);
    await expect(page.locator('#history-chart .axis').first()).toHaveText('0');
    // 2025 (92.521) frente al máximo, 2022 (97.654): un 94,7 % de la altura
    const height = async (i) => (await columns.nth(i).locator('.bar').boundingBox()).height;
    expect((await height(7)) / (await height(4))).toBeCloseTo(92521 / 97654, 1);
    await expect(columns.nth(0).locator('.value')).toBeHidden();
    await columns.nth(0).hover();
    await expect(columns.nth(0).locator('.value')).toBeVisible();
});

test('«acerca de los datos» explica qué es real y qué es de ejemplo', async ({ page }) => {
    await page.goto('/');
    await expect(page.locator('#about li').first()).toBeHidden();
    await page.locator('#about-link').click();
    await expect(page.locator('#about')).toContainText('Stock (de ejemplo)');
    await expect(page.locator('#about li').first()).toBeVisible();
});

test('una solicitud urgente aparece en los avisos', async ({ page, nodeRed }) => {
    nodeRed.addRequest('burgos', { urgent: true, quantity: 4 });
    await page.goto('/');
    await expect(page.locator('#alerts')).toContainText('Burgos pide 4 unidades de O− (urgente)');
    await expect(page.locator('#kpi-pending')).toHaveText('1');
});
