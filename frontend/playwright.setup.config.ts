import { defineConfig } from '@playwright/test';
import baseConfig from './playwright.config';

/** The first Admin's setup works once per database, so this test starts a stack of its own. */
export default defineConfig({
  ...baseConfig,
  testDir: 'e2e/admin-setup',
  testIgnore: [],
  globalSetup: './e2e/admin-setup/startEmptyStack.ts',
  use: { ...baseConfig.use, baseURL: 'https://localhost:8443' },
});
