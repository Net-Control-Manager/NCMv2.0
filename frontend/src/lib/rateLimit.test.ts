import { expect, test } from 'vitest';
import { createClient, createConfig } from '../api/client';
import { explainRateLimit } from './rateLimit';

function requestAnsweredWith(body: string, status: number) {
  const client = createClient(
    createConfig({
      baseUrl: 'https://ncm.test',
      fetch: () => Promise.resolve(new Response(body, { status })),
      throwOnError: true,
    }),
  );
  explainRateLimit(client);
  return client.post({ url: '/api/v1/admin/login' });
}

test('gives the 429 page of nginx a clear message', async () => {
  await expect(requestAnsweredWith('<html>429</html>', 429)).rejects.toEqual({
    code: 'TOO_MANY_REQUESTS',
    detail: 'Too many attempts from your network. Wait a minute, then try again.',
  });
});

test('leaves other errors as they are', async () => {
  await expect(requestAnsweredWith('{"code":"PASSWORD_WRONG"}', 401)).rejects.toEqual({
    code: 'PASSWORD_WRONG',
  });
});
