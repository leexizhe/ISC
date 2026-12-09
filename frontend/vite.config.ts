import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// The backend runs on :6005; proxying /api keeps the session cookie same-origin, so no CORS is needed.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 6004,
    proxy: {
      '/api': 'http://localhost:6005',
    },
  },
})
