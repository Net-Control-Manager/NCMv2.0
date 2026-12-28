import { randomUUID } from 'node:crypto';
import { expect, type Page, test } from '@playwright/test';

/** Another address each time, so an earlier run's login pause never counts. */
function unknownEmail() {
  return `${randomUUID()}@example.com`;
}

async function logIn(page: Page, email: string) {
  await page.getByLabel('Email address').fill(email);
  await page.getByLabel('Password').fill('a wrong password');
  const answer = page.waitForResponse('**/api/v1/admin/login');
  await page.getByRole('button', { name: 'Log in' }).click();
  await answer;
}

test('AC4_aWrongPasswordSaysNothingAboutTheAccount', async ({ page }) => {
  await page.goto('/admin/login');

  await logIn(page, unknownEmail());

  await expect(page.getByRole('alert')).toHaveText("The email address or password isn't right.");
});

test('AC14_aForgedAddressDoesNotAvoidTheLoginPause', async ({ page }) => {
  const email = unknownEmail();
  let attempt = 0;
  await page.route('**/api/v1/admin/login', async (route) => {
    attempt += 1;
    const headers = {
      ...route.request().headers(),
      'X-Forwarded-For': `203.0.113.${attempt.toString()}`,
    };
    await route.continue({ headers });
  });
  await page.goto('/admin/login');

  for (let wrongPasswords = 0; wrongPasswords < 5; wrongPasswords += 1) {
    await logIn(page, email);
    await expect(page.getByRole('alert')).toHaveText("The email address or password isn't right.");
  }
  await logIn(page, email);

  await expect(page.getByRole('alert')).toHaveText(
    'Too many wrong attempts. Try again in 15 minutes.',
  );
});

test('A21_AC22_theLoginWorksByKeyboardAlone', async ({ page }) => {
  await page.goto('/admin/login');
  const password = page.getByLabel('Password');

  await page.getByLabel('Email address').focus();
  await page.keyboard.type(unknownEmail());
  await page.keyboard.press('Tab');
  await expect(password).toBeFocused();
  await page.keyboard.type('a wrong password');
  await page.keyboard.press('Tab');
  await expect(page.getByRole('button', { name: 'Log in' })).toBeFocused();
  await page.keyboard.press('Enter');

  await expect(page.getByRole('alert')).toBeVisible();
});

test('tells the visitor to wait when nginx refuses more logins', async ({ page }) => {
  // The page nginx sends. Reaching the real limit would also block the other tests.
  await page.route('**/api/v1/admin/login', (route) =>
    route.fulfill({ status: 429, contentType: 'text/html', body: '<html>429</html>' }),
  );
  await page.goto('/admin/login');

  await logIn(page, unknownEmail());

  await expect(page.getByRole('alert')).toHaveText(
    'Too many attempts from your network. Wait a minute, then try again.',
  );
});
