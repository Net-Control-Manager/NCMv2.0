import { screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { completePasswordReset, requestAdminResetLink, requestUserResetLink } from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { AdminPasswordResetPage } from './AdminPasswordResetPage';
import { ConfirmPasswordResetPage } from './ConfirmPasswordResetPage';
import { UserPasswordResetPage } from './UserPasswordResetPage';

vi.mock('../../../api');

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(requestUserResetLink).mockResolvedValue(answer(undefined));
  vi.mocked(requestAdminResetLink).mockResolvedValue(answer(undefined));
  vi.mocked(completePasswordReset).mockResolvedValue(answer({ account: 'USER' }));
});

function open(path: string) {
  const router = createMemoryRouter(
    [
      { path: '/password-reset', element: <UserPasswordResetPage /> },
      { path: '/admin/password-reset', element: <AdminPasswordResetPage /> },
      { path: '/password-reset/confirm', element: <ConfirmPasswordResetPage /> },
    ],
    { initialEntries: [path] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

async function changePassword() {
  await fill('New password', 'a long new password');
  await fill('Repeat the new password', 'a long new password');
  press(/Change password/);
}

test.each([
  ['/password-reset', requestUserResetLink, requestAdminResetLink],
  ['/admin/password-reset', requestAdminResetLink, requestUserResetLink],
])('AC13_%s asks only for its own kind of account', async (path, expected, other) => {
  open(path);
  await fill('Email address', 'someone@example.com');

  press(/Send link/);

  // "If": the page doesn't know, and doesn't say, whether there is an account.
  expect(await screen.findByText(/^If someone@example\.com has an/)).toBeInTheDocument();
  expect(expected).toHaveBeenCalledWith({ body: { email: 'someone@example.com' } });
  expect(other).not.toHaveBeenCalled();
});

test('AC4_theUserPageDoesNotMentionAdmins', () => {
  open('/password-reset');

  expect(document.body).not.toHaveTextContent(/admin/i);
});

test('AC13_openingTheLinkRemovesItsTokenAndUsesNothingUp', async () => {
  const router = open('/password-reset/confirm#the-token');

  await waitFor(() => {
    expect(router.state.location.hash).toBe('');
  });
  expect(screen.getByLabelText('New password')).toBeInTheDocument();
  expect(completePasswordReset).not.toHaveBeenCalled();
});

test.each([
  ['USER', '/login'],
  ['ADMIN', '/admin/login'],
] as const)('AC13_after a reset the %s has to log in', async (account, loginPage) => {
  vi.mocked(completePasswordReset).mockResolvedValue(answer({ account }));
  open('/password-reset/confirm#the-token');

  await changePassword();

  expect(await screen.findByRole('link', { name: 'Log in' })).toHaveAttribute('href', loginPage);
  expect(completePasswordReset).toHaveBeenCalledWith({
    body: { token: 'the-token', password: 'a long new password' },
  });
});

test('AC13_aRefusedPasswordKeepsTheForm', async () => {
  vi.mocked(completePasswordReset).mockRejectedValueOnce({
    code: 'PASSWORD_LEAKED',
    detail: 'This password was leaked.',
  });
  open('/password-reset/confirm#the-token');
  await changePassword();
  expect(await screen.findByRole('alert')).toHaveTextContent('This password was leaked.');

  await changePassword();

  expect(await screen.findByRole('link', { name: 'Log in' })).toBeInTheDocument();
});

test.each(['#the-token', ''])('AC13_a refused link ("%s") leads to a new one', async (hash) => {
  vi.mocked(completePasswordReset).mockRejectedValue({ code: 'LINK_INVALID', detail: 'No.' });
  open(`/password-reset/confirm${hash}`);
  if (hash) await changePassword();

  expect(await screen.findByRole('link', { name: 'Get a new link' })).toHaveAttribute(
    'href',
    '/password-reset',
  );
});
