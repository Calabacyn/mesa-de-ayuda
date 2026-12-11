import { expect, type Page } from '@playwright/test'

/** Entra con una de las cuentas de prueba usando el acceso rápido del login. */
export async function loginAs(page: Page, role: 'Usuaria' | 'Agente') {
  await page.goto('./')
  await page.getByRole('button', { name: new RegExp(`^${role}`) }).click()
  const heading = role === 'Agente' ? 'Cola de tickets' : 'Mis tickets'
  await expect(page.getByRole('heading', { name: heading })).toBeVisible()
}
