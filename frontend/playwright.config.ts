import { defineConfig, devices } from '@playwright/test';

const backendPort = process.env.ORBE_E2E_BACKEND_PORT ?? '18081';
const frontendPort = process.env.ORBE_E2E_FRONTEND_PORT ?? '4173';
const dbPort = process.env.ORBE_E2E_DB_PORT ?? '55435';

const ambienteBase = Object.fromEntries(
  Object.entries(process.env).filter((entrada): entrada is [string, string] => {
    return typeof entrada[1] === 'string';
  }),
);

export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  expect: { timeout: 10_000 },
  fullyParallel: false,
  workers: 1,
  reporter: [['list']],
  use: {
    baseURL: `http://127.0.0.1:${frontendPort}`,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [
    {
      name: 'desktop-1440',
      use: {
        ...devices['Desktop Chrome'],
        viewport: { width: 1440, height: 900 },
      },
    },
    {
      name: 'mobile-390',
      use: {
        ...devices['Desktop Chrome'],
        viewport: { width: 390, height: 844 },
        isMobile: true,
        hasTouch: true,
      },
    },
  ],
  webServer: [
    {
      command: 'bash ../scripts/e2e-backend.sh',
      url: `http://127.0.0.1:${backendPort}/actuator/health`,
      reuseExistingServer: false,
      timeout: 120_000,
      env: {
        ...ambienteBase,
        ORBE_E2E_BACKEND_PORT: backendPort,
        ORBE_E2E_DB_PORT: dbPort,
      },
    },
    {
      command: `npm run preview -- --host 127.0.0.1 --port ${frontendPort} --strictPort`,
      url: `http://127.0.0.1:${frontendPort}/login`,
      reuseExistingServer: false,
      timeout: 60_000,
      env: {
        ...ambienteBase,
        VITE_API_TARGET: `http://127.0.0.1:${backendPort}`,
      },
    },
  ],
});
