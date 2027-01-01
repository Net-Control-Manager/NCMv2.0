import type { Page } from '@playwright/test';

/**
 * Everything that the browser complains about, such as content that our security headers block. Also
 * the router's warning about two blockers: it then asks only one of two questions.
 */
export function collectBrowserErrors(page: Page) {
  const errors: string[] = [];
  page.on('console', (message) => {
    const isAboutBlockers = message.text().includes('only supports one blocker');
    if (message.type() === 'error' || isAboutBlockers) errors.push(message.text());
  });
  page.on('pageerror', (error) => errors.push(error.message));
  return errors;
}
