import { defineConfig } from '@hey-api/openapi-ts';

export default defineConfig({
  input: '../backend/target/openapi.json',
  output: 'src/api',
  plugins: [
    // No base URL: the API is always on the same domain as the page (ARCHITECTURE §12).
    { name: '@hey-api/client-fetch', baseUrl: false, throwOnError: true },
    '@hey-api/typescript',
    '@hey-api/sdk',
  ],
});
