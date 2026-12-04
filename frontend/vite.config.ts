import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// The backend runs on :8080; proxying /api keeps the session cookie same-origin, so no CORS is needed.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
