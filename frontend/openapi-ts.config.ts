import { existsSync } from 'node:fs';
import { defineConfig } from '@hey-api/openapi-ts';

const apiDocument = '../backend/target/openapi.json';

// openapi-ts only prints a warning for a missing input and still succeeds, which would leave the
// build checking an old client. The backend build deletes the document, and its tests write it.
if (!existsSync(apiDocument)) {
  throw new Error(`${apiDocument} is missing. Run ./mvnw -pl backend test to create it.`);
}

export default defineConfig({
  input: apiDocument,
  output: 'src/api',
  plugins: [
    // No base URL: the API is always on the same domain as the page (ARCHITECTURE §12).
    { name: '@hey-api/client-fetch', baseUrl: false, throwOnError: true },
    '@hey-api/typescript',
    '@hey-api/sdk',
  ],
});
