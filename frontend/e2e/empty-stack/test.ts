import { type BrowserContext, type Request, test as base } from '@playwright/test';

/**
 * Like Playwright's own `test`. If a test fails, it also prints the requests to NCM that got an
 * error or no answer, because CI keeps nothing else of the browser. CI's log is public, so only the
 * method, path and result are printed: contents, and the part of a link after its #, hold secrets.
 */
export const test = base.extend<{ printFailedRequests: undefined }>({
  printFailedRequests: [
    async ({ browser, baseURL }, use, testInfo) => {
      const lines: string[] = [];
      const note = (request: Request, result: string) => {
        const { origin, pathname } = new URL(request.url());
        if (origin === baseURL) lines.push(`  ${request.method()} ${pathname}: ${result}`);
      };
      const listen = (context: BrowserContext) => {
        context.on('requestfailed', (request) => {
          note(request, request.failure()?.errorText ?? 'no answer');
        });
        context.on('response', (response) => {
          if (response.status() >= 400) note(response.request(), response.status().toString());
        });
      };
      browser.on('context', listen);
      await use(undefined);
      browser.off('context', listen);
      if (testInfo.status !== testInfo.expectedStatus && lines.length > 0) {
        console.log(`\nFailed requests of "${testInfo.title}":\n${lines.join('\n')}`);
      }
    },
    { auto: true },
  ],
});
