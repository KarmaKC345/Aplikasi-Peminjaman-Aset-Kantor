import { defineConfig, devices } from '@playwright/test'

/**
 * Test end-to-end di browser sungguhan. Butuh backend berjalan di :8080 (lihat README);
 * dev server frontend dijalankan otomatis bila belum menyala.
 */
export default defineConfig({
  testDir: './e2e',
  workers: 1, // skenario berbagi database yang sama
  timeout: 30_000,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:5173',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: {
    command: 'npm run dev -- --strictPort',
    url: 'http://localhost:5173',
    reuseExistingServer: true,
    timeout: 60_000,
  },
})
