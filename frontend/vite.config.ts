import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

const name = process.env.CODESPACE_NAME
const domain = process.env.GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN
const allowedHosts = name && domain ? [name + '-5173.' + domain] : []

export default defineConfig({
  plugins: [react()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    strictPort: true,
    allowedHosts,
    proxy: { '/api': 'http://127.0.0.1:8080' },
  },
})
