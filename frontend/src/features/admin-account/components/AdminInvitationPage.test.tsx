import { screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { acceptAdminInvitation } from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { AdminInvitationPage } from './AdminInvitationPage';

vi.mock('../../../api');

const PASSWORD = 'a long new password';

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('GUEST');
  vi.mocked(acceptAdminInvitation).mockResolvedValue(answer(undefined));
});

function openLink(hash = '#the-token') {
  const router = createMemoryRouter(
    [
      { path: '/admin/login', element: <p>Admin login page</p> },
      { path: '/admin/invitation', element: <AdminInvitationPage /> },
    ],
    { initialEntries: [`/admin/invitation${hash}`] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

async function choosePassword(repeatedPassword = PASSWORD) {
  await fill('New password', PASSWORD);
  await fill('Repeat the new password', repeatedPassword);
  press(/Continue/);
}

test('AC6_openingTheInvitationRemovesItsTokenAndUsesNothingUp', async () => {
  const router = openLink();

  await waitFor(() => {
    expect(router.state.location.hash).toBe('');
  });
  expect(router.state.historyAction).toBe('REPLACE');
  expect(screen.getByLabelText('New password')).toBeInTheDocument();
  expect(acceptAdminInvitation).not.toHaveBeenCalled();
});

test('AC6_afterChoosingAPasswordTheSetupFollows', async () => {
  openLink();

  await choosePassword();

  expect(await screen.findByText('Admin login page')).toBeInTheDocument();
  expect(acceptAdminInvitation).toHaveBeenCalledWith({
    body: { token: 'the-token', password: PASSWORD },
  });
});

test('AC6_refusesTwoDifferentPasswords', async () => {
  openLink();

  await choosePassword('another password');

  expect(await screen.findByText('The two passwords are different.')).toBeInTheDocument();
  expect(acceptAdminInvitation).not.toHaveBeenCalled();
});

test('AC6_aRefusedPasswordKeepsTheForm', async () => {
  vi.mocked(acceptAdminInvitation).mockRejectedValueOnce({
    code: 'PASSWORD_LEAKED',
    detail: 'This password was leaked.',
  });
  openLink();
  await choosePassword();
  expect(await screen.findByRole('alert')).toHaveTextContent('This password was leaked.');

  await choosePassword();

  expect(await screen.findByText('Admin login page')).toBeInTheDocument();
});

test.each([
  ['a link that was refused', '#the-token'],
  ['an address without a token', ''],
])('AC6_%s says how to go on', async (_, hash) => {
  vi.mocked(acceptAdminInvitation).mockRejectedValue({ code: 'LINK_INVALID', detail: 'No.' });
  openLink(hash);
  if (hash) await choosePassword();

  expect(await screen.findByRole('link', { name: 'Log in' })).toHaveAttribute(
    'href',
    '/admin/login',
  );
  expect(screen.getByRole('alert')).toHaveTextContent('for a new invitation');
});

test('AC6_aReloadAfterChoosingThePasswordLeadsToTheSetup', async () => {
  visitorIs('ADMIN', 'ADMIN_SETUP');

  openLink('');

  expect(await screen.findByText('Admin login page')).toBeInTheDocument();
});
