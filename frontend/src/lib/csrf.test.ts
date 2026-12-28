import { afterEach, expect, test, vi } from 'vitest';
import { createClient, createConfig } from '../api/client';
import { sendCsrfToken } from './csrf';

afterEach(() => {
  document.cookie = 'XSRF-TOKEN=; Max-Age=0';
});

async function headerOfNextRequest() {
  const fetch = vi.fn<(request: Request) => Promise<Response>>();
  fetch.mockResolvedValue(new Response(null, { status: 204 }));
  const client = createClient(
    createConfig({ baseUrl: 'https://ncm.test', fetch: fetch as typeof globalThis.fetch }),
  );
  sendCsrfToken(client);
  await client.post({ url: '/api/v1/logout' });
  return fetch.mock.calls[0]?.[0].headers.get('X-XSRF-TOKEN');
}

test('AC3_sendsTheTokenFromTheCookieByItself', async () => {
  document.cookie = 'other=1';
  document.cookie = 'XSRF-TOKEN=token-1';

  expect(await headerOfNextRequest()).toBe('token-1');
});

test('sends no header without a cookie', async () => {
  expect(await headerOfNextRequest()).toBeNull();
});
