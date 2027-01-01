import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  releaseUserStation,
  removeUserAuthenticatorApp,
  requestUserEmailChange,
  restoreUser,
  searchUsers,
  sendUserPasswordResetLink,
  startImpersonation,
  suspendUser,
  unsuspendUser,
  type UserResponse,
} from '../../../api';
import { loadPage } from '../../../lib/loadPage';
import { fill } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { UsersPage } from './UsersPage';

vi.mock('../../../api');
vi.mock('../../../lib/loadPage');

const USER: UserResponse = {
  id: '1',
  email: 'user@example.com',
  isSuspended: false,
  isDeleted: false,
  hasAuthenticatorApp: true,
  usesEmailCodes: false,
  stations: [{ id: 7, callsign: 'N0CALL', kind: 'HAM', isDeactivated: false }],
};
const DELETED: UserResponse = {
  ...USER,
  id: '2',
  email: 'gone@example.com',
  isDeleted: true,
  hasAuthenticatorApp: false,
  stations: [],
};

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN');
  vi.mocked(searchUsers).mockResolvedValue(
    answer({
      content: [USER, DELETED],
      page: { number: 0, size: 20, totalElements: 2, totalPages: 1 },
    }),
  );
});

async function manage(email: string) {
  renderWithQueryClient(<UsersPage />);
  fireEvent.click(await screen.findByRole('button', { name: `Manage ${email}` }));
}

function pressIn(dialogName: string, buttonName: RegExp | string) {
  const dialog = within(screen.getByRole('dialog', { name: dialogName }));
  fireEvent.click(dialog.getByRole('button', { name: buttonName }));
}

test('AC4_usersAreSearchedAndFilteredByTheServer', async () => {
  renderWithQueryClient(<UsersPage />);
  expect(await screen.findByRole('cell', { name: 'N0CALL' })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'App' })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'Deleted' })).toBeInTheDocument();

  await fill('Email address or callsign', 'n0c');
  fireEvent.click(screen.getByRole('button', { name: /Search/ }));
  fireEvent.change(screen.getByLabelText('Status'), { target: { value: 'SUSPENDED' } });

  await waitFor(() => {
    expect(searchUsers).toHaveBeenLastCalledWith(
      expect.objectContaining({ body: { text: 'n0c', status: 'SUSPENDED' } }),
    );
  });
});

test('AC4_anAdminSuspendsAUserAfterConfirming', async () => {
  vi.mocked(suspendUser).mockResolvedValue(answer(USER));
  await manage(USER.email);
  pressIn(USER.email, 'Suspend');
  expect(suspendUser).not.toHaveBeenCalled();

  pressIn('Suspend this User?', 'Suspend');

  expect(await screen.findByText('user@example.com is suspended.')).toBeInTheDocument();
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
});

test('AC4_anAdminEndsASuspensionAfterConfirming', async () => {
  const suspended = { ...USER, isSuspended: true };
  vi.mocked(searchUsers).mockResolvedValue(
    answer({
      content: [suspended],
      page: { number: 0, size: 20, totalElements: 1, totalPages: 1 },
    }),
  );
  vi.mocked(unsuspendUser).mockResolvedValue(answer(USER));
  await manage(USER.email);
  pressIn(USER.email, 'End suspension');
  expect(unsuspendUser).not.toHaveBeenCalled();

  pressIn('End the suspension?', 'End suspension');

  expect(await screen.findByText('user@example.com is no longer suspended.')).toBeInTheDocument();
});

test('AC4_aDeletedUserCanOnlyBeRestoredOrSuspended', async () => {
  vi.mocked(restoreUser).mockResolvedValue(answer(DELETED));
  await manage(DELETED.email);
  const names = within(screen.getByRole('dialog'))
    .getAllByRole('button')
    .map((button) => button.textContent);
  expect(names).toEqual(['Suspend', 'Restore account', '×']);

  pressIn(DELETED.email, 'Restore account');
  pressIn('Restore this account?', 'Restore account');

  expect(await screen.findByText('The account gone@example.com is restored.')).toBeInTheDocument();
});

test('AC5_anAdminSendsAResetLinkAndIsToldThatTheyNeverSeeIt', async () => {
  vi.mocked(sendUserPasswordResetLink).mockResolvedValue(answer(undefined));
  await manage(USER.email);
  pressIn(USER.email, 'Send reset link');
  expect(screen.getByText(/You never see the link/)).toBeInTheDocument();

  pressIn('Send a password reset link?', 'Send reset link');

  expect(await screen.findByText(/is on its way to user@example.com/)).toBeInTheDocument();
  expect(sendUserPasswordResetLink).toHaveBeenCalledWith({ path: { id: '1' } });
});

test('AC6_anAdminStartsAnEmailChange', async () => {
  vi.mocked(requestUserEmailChange).mockResolvedValue(answer(undefined));
  await manage(USER.email);
  pressIn(USER.email, 'Change email address');

  await fill('New email address', 'new@example.com');
  pressIn('Change the email address', /Send email/);

  expect(await screen.findByText(/Nothing changes until it is confirmed/)).toBeInTheDocument();
  expect(requestUserEmailChange).toHaveBeenCalledWith({
    path: { id: '1' },
    body: { newEmail: 'new@example.com' },
  });
});

test('AC7_theAppIsRemovedOnlyAfterCheckingWhoTheUserIs', async () => {
  vi.mocked(removeUserAuthenticatorApp).mockResolvedValue(answer(undefined));
  await manage(USER.email);
  pressIn(USER.email, 'Remove authenticator app');

  pressIn('Remove the authenticator app?', /Remove authenticator app/);
  expect(await screen.findByText('Check first who the User is.')).toBeInTheDocument();
  expect(removeUserAuthenticatorApp).not.toHaveBeenCalled();

  fireEvent.click(screen.getByRole('checkbox'));
  pressIn('Remove the authenticator app?', /Remove authenticator app/);

  expect(await screen.findByText(/authenticator app of user@example.com is removed/)).toBeVisible();
  expect(removeUserAuthenticatorApp).toHaveBeenCalledWith({
    path: { id: '1' },
    body: { isIdentityChecked: true },
  });
});

test('AC9_anAdminActsAsAUserOnTheOpenedSite', async () => {
  vi.mocked(startImpersonation).mockResolvedValue(answer(undefined));
  await manage(USER.email);
  pressIn(USER.email, 'Act as this User');

  pressIn('Act as this User?', 'Act as this User');

  await waitFor(() => {
    expect(loadPage).toHaveBeenCalledWith('/');
  });
  expect(startImpersonation).toHaveBeenCalledWith({ path: { id: '1' } });
});

test('AC8_anAdminReleasesAStationButCannotClaimOne', async () => {
  vi.mocked(releaseUserStation).mockResolvedValue(answer(undefined));
  await manage(USER.email);
  expect(screen.queryByRole('button', { name: /claim/i })).not.toBeInTheDocument();
  pressIn(USER.email, 'Release N0CALL');

  pressIn('Release this Station?', 'Release N0CALL');

  expect(await screen.findByText('N0CALL is released.')).toBeInTheDocument();
  expect(releaseUserStation).toHaveBeenCalledWith({ path: { id: '1', stationId: 7 } });
});
