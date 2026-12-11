import { expect, test } from '@playwright/test'
import { loginAs } from './helpers.ts'

test.beforeEach(async ({ page }) => {
  await loginAs(page, 'Agente')
})

test('la cola filtra los tickets con plazo vencido', async ({ page }) => {
  const rows = page.locator('table.tickets tbody tr')
  await expect(rows.first()).toBeVisible()

  await page.getByRole('checkbox', { name: 'Solo vencidos' }).check()
  await expect(page.getByText(/^\d+ tickets$/)).toBeVisible()
  const count = await rows.count()
  expect(count).toBeGreaterThan(0)
  for (let i = 0; i < count; i++) {
    await expect(rows.nth(i)).toContainText('Vencido')
  }
})

test('la cola filtra por prioridad', async ({ page }) => {
  await page.getByLabel('Prioridad').selectOption('CRITICAL')
  const rows = page.locator('table.tickets tbody tr')
  await expect(rows.first()).toContainText('Crítica')
  for (const row of await rows.all()) {
    await expect(row).toContainText('Crítica')
  }
})

test('el tablero muestra los indicadores', async ({ page }) => {
  await page.getByRole('link', { name: 'Tablero' }).click()
  await expect(page.getByRole('heading', { name: 'Tablero' })).toBeVisible()
  await expect(page.getByText('Activos con plazo vencido')).toBeVisible()
  await expect(page.getByText('Primera respuesta a tiempo')).toBeVisible()
  await expect(page.getByText(/\d+(,\d)? %/).first()).toBeVisible()
})
