import { expect, test } from '@playwright/test'
import { loginAs } from './helpers.ts'

/**
 * Recorre la vida de un ticket con dos sesiones a la vez, como en la realidad:
 * la usuaria lo abre, la agente lo toma, deja una nota interna, responde y lo resuelve,
 * y la usuaria confirma el cierre.
 */
test('ciclo completo de un ticket entre usuaria y agente', async ({ page: user, browser }) => {
  const title = `Prueba E2E ${Date.now()}`
  const internalNote = 'Revisar el servidor de turnos antes de responder'
  const reply = '¿Desde qué computadora te pasa?'

  // 1. La usuaria abre un ticket crítico
  await loginAs(user, 'Usuaria')
  await user.getByRole('button', { name: 'Nuevo ticket' }).click()
  await user.getByLabel('Asunto').fill(title)
  await user.getByLabel('Descripción').fill('El sistema de turnos queda en blanco al abrirlo.')
  await user.getByLabel('Prioridad').selectOption('CRITICAL')
  await expect(user.getByText(/primera respuesta llega en menos de 1 h/)).toBeVisible()
  await user.getByRole('button', { name: 'Crear ticket' }).click()

  await expect(user.getByRole('heading', { name: title })).toBeVisible()
  await expect(user.locator('.pill')).toHaveText('Abierto')
  await expect(user.locator('.sla-card').first()).toContainText('Vence en')

  // 2. La agente lo encuentra en la cola y lo toma
  const agentContext = await browser.newContext()
  const agent = await agentContext.newPage()
  await loginAs(agent, 'Agente')
  await agent.getByLabel('Asignado').selectOption('unassigned')
  await agent.getByRole('link', { name: title }).click()
  await agent.getByRole('button', { name: 'Tomar ticket' }).click()
  await expect(agent.locator('.pill')).toHaveText('En curso')

  // 3. Nota interna: no cuenta como respuesta
  await agent.getByRole('checkbox', { name: 'Nota interna' }).check()
  await agent.getByRole('textbox').fill(internalNote)
  await agent.getByRole('button', { name: 'Guardar nota' }).click()
  await expect(agent.getByText(internalNote)).toBeVisible()
  await expect(agent.locator('.sla-card').first()).not.toContainText('Cumplido')

  // 4. Respuesta pública: cumple el plazo de primera respuesta
  await agent.getByRole('textbox').fill(reply)
  await agent.getByRole('button', { name: 'Enviar' }).click()
  await expect(agent.locator('.sla-card').first()).toContainText('Cumplido')

  // 5. La usuaria ve la respuesta pero no la nota interna
  await user.reload()
  await expect(user.getByText(reply)).toBeVisible()
  await expect(user.getByText(internalNote)).toHaveCount(0)

  // 6. La agente lo resuelve
  await agent.getByRole('button', { name: 'Marcar resuelto' }).click()
  await expect(agent.locator('.pill')).toHaveText('Resuelto')
  await expect(agent.locator('.sla-card').nth(1)).toContainText('Cumplido')

  // 7. La usuaria confirma y queda cerrado, sin poder responder más
  await user.reload()
  await user.getByRole('button', { name: 'Confirmar y cerrar' }).click()
  await expect(user.locator('.pill')).toHaveText('Cerrado')
  await expect(user.getByText('El ticket está cerrado y no admite más mensajes.')).toBeVisible()
  await expect(user.getByText(/pasó el estado de Resuelto a Cerrado/)).toBeVisible()

  await agentContext.close()
})
