import { expect, test } from '@playwright/test'
import { loginAs } from './helpers.ts'

test('una contraseña incorrecta muestra el error', async ({ page }) => {
  await page.goto('./')
  await page.getByLabel('Email').fill('agente@demo.com')
  await page.getByLabel('Contraseña').fill('incorrecta')
  await page.getByRole('button', { name: 'Ingresar' }).click()
  await expect(page.getByRole('alert')).toHaveText('Email o contraseña incorrectos')
})

test('el login con formulario lleva a la pantalla del rol', async ({ page }) => {
  await page.goto('./')
  await page.getByLabel('Email').fill('usuario@demo.com')
  await page.getByLabel('Contraseña').fill('demo1234')
  await page.getByRole('button', { name: 'Ingresar' }).click()
  await expect(page.getByRole('heading', { name: 'Mis tickets' })).toBeVisible()
})

test('la usuaria no puede entrar a las pantallas de agente', async ({ page }) => {
  await loginAs(page, 'Usuaria')
  await page.goto('./#/tablero')
  await expect(page).toHaveURL(/#\/mis-tickets$/)
  await expect(page.getByRole('link', { name: 'Tablero' })).toHaveCount(0)
})

test('salir cierra la sesión', async ({ page }) => {
  await loginAs(page, 'Agente')
  await page.getByRole('button', { name: 'Salir' }).click()
  await expect(page.getByRole('heading', { name: 'Probar la demo' })).toBeVisible()
  await page.goto('./#/cola')
  await expect(page).toHaveURL(/#\/login$/)
})
