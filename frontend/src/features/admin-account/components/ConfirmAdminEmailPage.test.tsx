import { screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { confirmAdminEmailChange, enterSecondFactor, logInAdmin } from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { ConfirmAdminEmailPage } from './ConfirmAdminEmailPage';

vi.mock('../../../api');

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN');
  vi.mocked(confirmAdminEmailChange).mockResolvedValue(answer(undefined));
  vi.mocked(logInAdmin).mockResolvedValue(answer(undefined));
  vi.mocked(enterSecondFactor).mockResolvedValue(answer(undefined));
});

function openLink(hash = '#the-token') {
  const router = createMemoryRouter(
    [{ path: '/admin/confirm-email', element: <ConfirmAdminEmailPage /> }],
    { initialEntries: [`/admin/confirm-email${hash}`] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

async function confirm() {
  await screen.findByRole('heading', { name: 'Confirm your new email address' });
  press('Confirm new address');
}

test('AC6_openingTheLinkRemovesItsTokenAndChangesNothing', async () => {
  const router = openLink();

  await screen.findByRole('heading', { name: 'Confirm your new email address' });

  expect(router.state.location.hash).toBe('');
  expect(router.state.historyAction).toBe('REPLACE');
  expect(confirmAdminEmailChange).not.toHaveBeenCalled();
});

test.each(['GUEST', 'USER'] as const)(
  'AC6_a %s logs in as the Admin with a code and then confirms',
  async (visitor) => {
    visitorIs(visitor);
    openLink();
    await fill('Email address', 'old@example.com');
    await fill('Password', 'the password');
    visitorIs('ADMIN', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE']);
    press(/Log in/);
    await fill('Code from your app', '123456');
    visitorIs('ADMIN');
    press(/Continue/);

    await confirm();

    expect(await screen.findByText(/log in to your Admin account with the new/)).toBeVisible();
    expect(confirmAdminEmailChange).toHaveBeenCalledWith({ body: { token: 'the-token' } });
  },
);

test.each([
  ['LINK_INVALID', "This link doesn't work"],
  ['EMAIL_IN_USE', 'This address already has an Admin account'],
])('AC6_the answer %s is explained', async (code, title) => {
  vi.mocked(confirmAdminEmailChange).mockRejectedValue({ code, detail: 'No.' });
  openLink();

  await confirm();

  expect(await screen.findByRole('heading', { name: title })).toBeInTheDocument();
});

test('AC20_aFailedRequestCanBeTriedAgain', async () => {
  vi.mocked(confirmAdminEmailChange).mockRejectedValueOnce(new Error('offline'));
  openLink();
  await confirm();
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');

  press('Confirm new address');

  await waitFor(() => {
    expect(confirmAdminEmailChange).toHaveBeenCalledTimes(2);
  });
});

test('AC6_withoutATokenThePageSaysToOpenTheLinkAgain', async () => {
  openLink('');

  expect(await screen.findByRole('heading', { name: 'Open the link again' })).toBeInTheDocument();
});
