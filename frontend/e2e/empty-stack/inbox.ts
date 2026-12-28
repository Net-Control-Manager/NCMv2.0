import { expect } from '@playwright/test';
import { rememberPrivate } from './privateValues';

interface Email {
  to: string[];
  subject: string;
  text_body: string;
}

/** The emails that NCM sent to one address, oldest first, as `emailStandIn` keeps them. */
export class Inbox {
  readonly address: string;
  private read = 0;

  constructor(address: string) {
    this.address = rememberPrivate(address);
  }

  /** Waits, because NCM sends most emails after it has answered. */
  async nextEmail() {
    let email: Email | undefined;
    await expect(async () => {
      email = (await this.emails())[this.read];
      expect(email, 'an unread email').toBeDefined();
    }).toPass({ timeout: 15_000 });
    this.read += 1;
    return email as Email;
  }

  /** The page and token of the link in the next email. Its host has no port, so it is left out. */
  async nextLink() {
    const { text_body: body } = await this.nextEmail();
    const { pathname, hash } = new URL(/https:\S+#\S+/.exec(body)?.[0] ?? '');
    rememberPrivate(hash.slice(1));
    return pathname + hash;
  }

  async nextCode() {
    const { text_body: body } = await this.nextEmail();
    return rememberPrivate(/\b\d{6}\b/.exec(body)?.[0] ?? '');
  }

  private async emails() {
    const answer = await fetch('http://127.0.0.1:8025');
    return ((await answer.json()) as Email[]).filter(({ to }) => to.includes(this.address));
  }
}
