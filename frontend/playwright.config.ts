import { defineConfig, devices } from '@playwright/test';

// Runs against the Docker stack, which must be up already: docker compose up -d --build --wait
export default defineConfig({
  testDir: 'e2e',
  // Needs a stack of its own: npm run e2e:setup
  testIgnore: 'admin-setup/**',
  forbidOnly: !!process.env.CI,
  use: {
    baseURL: 'https://localhost',
    // The development certificate is self-signed.
    ignoreHTTPSErrors: true,
  },
  projects: [{ name: 'chromium', use: devices['Desktop Chrome'] }],
});
