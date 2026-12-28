import { randomBytes } from 'node:crypto';

// Read by docker-compose.setup-test.yml, and by the tests, which run in another process.
process.env.NCM_SETUP_TEST_PASSWORD ??= randomBytes(18).toString('base64');

/** Exists only in the stack that `startEmptyStack` starts. The email is in the Compose file. */
export const FIRST_ADMIN = {
  email: 'setup-test@example.com',
  initialPassword: process.env.NCM_SETUP_TEST_PASSWORD,
  newPassword: randomBytes(18).toString('base64'),
};
