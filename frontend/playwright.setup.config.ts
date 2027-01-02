import { defineConfig, devices } from '@playwright/test';
import baseConfig from './playwright.config';

/**
 * The first Admin's setup works once per database, and emails must not really be sent, so these
 * tests start a stack of their own. NCM can send emails only after the Admin has entered the keys.
 */
export default defineConfig({
  ...baseConfig,
  testDir: 'e2e/empty-stack',
  testIgnore: [],
  globalSetup: './e2e/empty-stack/startEmptyStack.ts',
  // One test at a time: together they would reach nginx's login limit.
  workers: 1,
  use: { ...baseConfig.use, baseURL: 'https://localhost:8443' },
  projects: [
    { name: 'admin-setup', testMatch: 'adminSetup.spec.ts', use: devices['Desktop Chrome'] },
    {
      name: 'accounts',
      testMatch: [
        'accounts.spec.ts',
        'accountPage.spec.ts',
        'stations.spec.ts',
        'groups.spec.ts',
        'adminGroups.spec.ts',
      ],
      dependencies: ['admin-setup'],
      use: devices['Desktop Chrome'],
    },
    { name: 'logs', testMatch: 'logs.spec.ts', dependencies: ['accounts'] },
  ],
});
