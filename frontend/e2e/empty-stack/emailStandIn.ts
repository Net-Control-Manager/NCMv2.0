import { createServer } from 'node:http';
import { text } from 'node:stream/consumers';

/**
 * Stands in for SMTP2Go in the stack of `npm run e2e:setup`, where it runs as a container. It
 * accepts every email, sends none, and gives them all back to `Inbox`.
 */
const PORT = 8025;
const ACCEPTED = { data: { email_id: 'stand-in', succeeded: 1, failed: 0 } };

const emails: unknown[] = [];

createServer((request, response) => {
  void text(request).then((body) => {
    if (request.method === 'POST') emails.push(JSON.parse(body));
    response.setHeader('Content-Type', 'application/json');
    response.end(JSON.stringify(request.method === 'POST' ? ACCEPTED : emails));
  });
}).listen(PORT);
