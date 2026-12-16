import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// /api diteruskan ke Spring Boot, sehingga browser melihat satu origin dan tidak perlu CORS saat dev.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: './src/test/setup.js',
    // e2e/*.spec.js dijalankan Playwright, bukan Vitest
    include: ['src/**/*.test.{js,jsx}'],
    css: false,
  },
})
