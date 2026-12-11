import { defineConfig, devices } from '@playwright/test'

/**
 * Pruebas de punta a punta: levanta la API con la base en memoria (perfil demo)
 * y el frontend en puertos propios, así cada corrida arranca con datos limpios.
 */
const API_PORT = 8091
const WEB_PORT = 5291
const isWindows = process.platform === 'win32'

export default defineConfig({
  testDir: './e2e',
  fullyParallel: false,
  workers: 1,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: `http://localhost:${WEB_PORT}/`,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: [
    {
      command: `${isWindows ? '.\\mvnw.cmd' : './mvnw'} -q -B spring-boot:run -Dspring-boot.run.profiles=demo`,
      cwd: '../api',
      url: `http://localhost:${API_PORT}/actuator/health`,
      timeout: 240_000,
      reuseExistingServer: false,
      env: {
        PORT: String(API_PORT),
        JWT_SECRET: 'secreto-e2e-con-al-menos-treinta-y-dos-caracteres',
        CORS_ORIGINS: `http://localhost:${WEB_PORT}`,
      },
    },
    {
      command: `npx vite --port ${WEB_PORT} --strictPort --bypass-lock`,
      url: `http://localhost:${WEB_PORT}/`,
      timeout: 60_000,
      reuseExistingServer: false,
      env: { VITE_API_URL: `http://localhost:${API_PORT}` },
    },
  ],
})
