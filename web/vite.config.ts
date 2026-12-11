import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// base relativa: el mismo build sirve en localhost y en GitHub Pages (/mesa-de-ayuda/).
export default defineConfig({
  plugins: [react()],
  base: './',
  server: { port: 5290, strictPort: true },
})
