import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// The backend runs on :6005; proxying /api keeps the session cookie same-origin, so no CORS is needed. The e2e run
// points the proxy at its own backend (:5005) through ISC_API_URL.
// host: true listens on the LAN too, so a phone on the same Wi-Fi can open http://<this PC's IP>:6004.
export default defineConfig({
  plugins: [react()],
  server: {
    host: true,
    port: 6004,
    proxy: {
      '/api': process.env.ISC_API_URL ?? 'http://localhost:6005',
    },
  },
})
