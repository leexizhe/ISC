import { defineConfig, devices } from '@playwright/test'

// The e2e stack mirrors the dev ports on 5XXX: MySQL 5001, Mailpit 5002 / 5003, frontend 5004, backend 5005.
// `npm run e2e` first recreates the e2e MySQL and Mailpit containers (empty), then this config starts a backend (which
// creates the schema) and a Vite server that proxies to it, and the setup project loads the demo data
// (e2e/demo-data.setup.ts). The dev stack on 6XXX can keep running alongside.
const FRONTEND_URL = 'http://localhost:5004'
const BACKEND_URL = 'http://localhost:5005'
// Windows Application Control on the dev PC blocks the browsers Playwright downloads, so tests drive the installed
// Microsoft Edge. Set PW_CHANNEL=chromium (after `npx playwright install chromium`) where downloads are allowed.
const CHANNEL = process.env.PW_CHANNEL ?? 'msedge'
const AUTH_STATE = 'e2e/.auth/counter.json'

export default defineConfig({
  testDir: 'e2e',
  // One shared demo dataset: run tests one at a time, and never retry (a retry would see the first try's changes).
  fullyParallel: false,
  workers: 1,
  retries: 0,
  forbidOnly: !!process.env.CI,
  timeout: 60_000,
  expect: { timeout: 10_000 },
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: FRONTEND_URL,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [
    { name: 'setup', testMatch: '*.setup.ts', use: { channel: CHANNEL } },
    {
      name: 'desktop',
      testMatch: 'specs/*.spec.ts',
      testIgnore: 'specs/mobile.spec.ts',
      dependencies: ['setup'],
      use: { ...devices['Desktop Edge'], channel: CHANNEL, storageState: AUTH_STATE },
    },
    {
      name: 'mobile',
      testMatch: 'specs/mobile.spec.ts',
      dependencies: ['setup'],
      use: { ...devices['Pixel 7'], channel: CHANNEL, storageState: AUTH_STATE },
    },
  ],
  webServer: [
    {
      command: 'mvn -q -f ../backend/pom.xml spring-boot:run "-Dspring-boot.run.profiles=local"',
      url: `${BACKEND_URL}/actuator/health`,
      timeout: 240_000,
      reuseExistingServer: false,
      stdout: 'ignore',
      stderr: 'pipe',
      env: {
        ISC_PORT: '5005',
        ISC_DB_URL: 'jdbc:mysql://localhost:5001/isc?connectionTimeZone=UTC',
        ISC_MAIL_PORT: '5002',
      },
    },
    {
      command: 'npx vite --port 5004 --strictPort',
      url: FRONTEND_URL,
      timeout: 60_000,
      reuseExistingServer: false,
      env: { ISC_API_URL: BACKEND_URL },
    },
  ],
})
