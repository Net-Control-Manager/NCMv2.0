import type { Client } from '../api/client';
import { type Problem, readProblem } from './problem';

const TOO_MANY_REQUESTS: Problem = {
  code: 'TOO_MANY_REQUESTS',
  detail: 'Too many attempts from your network. Wait a minute, then try again.',
};

/** nginx refuses too many login requests with a web page of its own, not with Problem Details. */
export function explainRateLimit(client: Client) {
  client.interceptors.error.use((error, response) =>
    response?.status === 429 && !readProblem(error) ? TOO_MANY_REQUESTS : error,
  );
}
