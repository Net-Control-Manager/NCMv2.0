import type { Client } from '../api/client';

const TOKEN_COOKIE = 'XSRF-TOKEN';
const TOKEN_HEADER = 'X-XSRF-TOKEN';

/** Another website can't read our cookie, so sending it back proves the request is from this page. */
export function sendCsrfToken(client: Client) {
  client.interceptors.request.use((request) => {
    const token = readTokenCookie();
    if (token) request.headers.set(TOKEN_HEADER, token);
    return request;
  });
}

function readTokenCookie() {
  const prefix = `${TOKEN_COOKIE}=`;
  return document.cookie
    .split('; ')
    .find((cookie) => cookie.startsWith(prefix))
    ?.slice(prefix.length);
}
