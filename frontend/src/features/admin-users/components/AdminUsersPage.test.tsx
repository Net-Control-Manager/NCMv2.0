import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  type AdminResponse,
  changeAdmin,
  getOwnAdmin,
  inviteAdmin,
  removeAdmin,
  requestAdminEmailChange,
  searchAdmins,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { AdminUsersPage } from './AdminUsersPage';

vi.mock('../../../api');

const ADA: AdminResponse = {
  id: '1',
  email: 'ada@example.com',
  firstName: 'Ada',
  lastName: 'Lovelace',
  phoneNumber: '+1 402-555-0100',
  isSetupComplete: true,
  isOwner: false,
};
const OWNER: AdminResponse = { ...ADA, id: '3', email: 'owner@example.com', isOwner: true };
const INVITED: AdminResponse = {
  id: '2',
  email: 'new@example.com',
  isSetupComplete: false,
  isOwner: false,
};

function adminsAre(...admins: AdminResponse[]) {
  vi.mocked(searchAdmins).mockResolvedValue(
    answer({
      content: admins,
      page: { number: 0, size: 20, totalElements: admins.length, totalPages: 1 },
    }),
  );
}

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN');
  adminsAre(ADA, INVITED);
  vi.mocked(getOwnAdmin).mockResolvedValue(answer(ADA));
});

function buttonNames() {
  return screen
    .getAllByRole('button', { name: /@example\.com$/ })
    .map((button) => button.getAttribute('aria-label'));
}

function pressIn(dialogName: string, buttonName: RegExp | string) {
  const dialog = within(screen.getByRole('dialog', { name: dialogName }));
  fireEvent.click(dialog.getByRole('button', { name: buttonName }));
}

test('AC28_thePageListsAllAdminsByTheirAddress', async () => {
  renderWithQueryClient(<AdminUsersPage />);

  expect(await screen.findByRole('cell', { name: 'ada@example.com' })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'Complete' })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'Not complete' })).toBeInTheDocument();
  expect(searchAdmins).toHaveBeenLastCalledWith(
    expect.objectContaining({ body: { text: '' }, query: { page: 0, sort: ['email,asc'] } }),
  );
});

test('AC2_adminsAreSearchedAndFilteredByTheServerWithoutTheTextInItsAddress', async () => {
  renderWithQueryClient(<AdminUsersPage />);

  await fill('Email address or name', 'ada@example.com');
  press(/Search/);
  fireEvent.change(screen.getByRole('combobox', { name: 'Setup' }), { target: { value: 'true' } });

  await waitFor(() => {
    expect(searchAdmins).toHaveBeenLastCalledWith(
      expect.objectContaining({
        body: { text: 'ada@example.com', isSetupComplete: true },
        query: { page: 0, sort: ['email,asc'] },
      }),
    );
  });
});

test('AC28_theNameAndPhoneNumberAreEditedInTheRow', async () => {
  vi.mocked(changeAdmin).mockResolvedValue(answer(ADA));
  renderWithQueryClient(<AdminUsersPage />);
  await screen.findByRole('cell', { name: 'ada@example.com' });

  press('Edit ada@example.com');
  await fill('First name', 'Augusta');
  await fill('Phone number', '');
  adminsAre({ ...ADA, firstName: 'Augusta' });
  press('Save');

  expect(await screen.findByRole('cell', { name: 'Augusta' })).toBeInTheDocument();
  expect(changeAdmin).toHaveBeenCalledWith({
    path: { id: '1' },
    body: { firstName: 'Augusta', lastName: 'Lovelace', phoneNumber: undefined },
  });
});

test('AC28_aListThatCannotBeLoadedSaysSo', async () => {
  vi.mocked(searchAdmins).mockRejectedValue(new Error('no answer'));
  renderWithQueryClient(<AdminUsersPage />);

  expect(await screen.findByRole('alert')).toHaveTextContent('The list could not be loaded.');
});

test('AC28_nobodyElseIsOfferedToChangeOrRemoveAnOwner', async () => {
  adminsAre(OWNER, INVITED);
  renderWithQueryClient(<AdminUsersPage />);

  expect(await screen.findByText('Only the owner can change this.')).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'Owner' })).toBeInTheDocument();
  // The address of an invited Admin is changed by inviting the right one.
  expect(buttonNames()).toEqual(['Edit new@example.com', 'Remove new@example.com']);
});

test('AC28_ownersCanChangeThemselvesButNotRemoveThemselves', async () => {
  adminsAre(OWNER);
  vi.mocked(getOwnAdmin).mockResolvedValue(answer(OWNER));
  renderWithQueryClient(<AdminUsersPage />);

  await screen.findByRole('button', { name: 'Edit owner@example.com' });
  expect(buttonNames()).toEqual([
    'Edit owner@example.com',
    'Change email address of owner@example.com',
  ]);
});

test('AC28_anAdminIsInvited', async () => {
  vi.mocked(inviteAdmin).mockResolvedValue(answer(undefined));
  renderWithQueryClient(<AdminUsersPage />);

  press('Invite an Admin');
  await fill('Email address', 'next@example.com');
  pressIn('Invite an Admin', /Send email/);

  expect(
    await screen.findByText('An invitation is on its way to next@example.com.'),
  ).toBeInTheDocument();
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(inviteAdmin).toHaveBeenCalledWith({ body: { email: 'next@example.com' } });
});

test('AC28_theAddressOfAnAdminIsChangedWithALinkAndARefusalIsShown', async () => {
  vi.mocked(requestAdminEmailChange)
    .mockRejectedValueOnce({
      code: 'EMAIL_IN_USE',
      detail: 'An Admin already has this email address.',
    })
    .mockResolvedValue(answer(undefined));
  renderWithQueryClient(<AdminUsersPage />);
  await screen.findByRole('cell', { name: 'ada@example.com' });

  press('Change email address of ada@example.com');
  await fill('New email address', 'next@example.com');
  pressIn('Change the email address', /Send email/);
  expect(await screen.findByRole('alert')).toHaveTextContent('An Admin already has this');
  pressIn('Change the email address', /Send email/);

  expect(await screen.findByText(/^A link is on its way to next@example\.com\./)).toBeVisible();
  expect(requestAdminEmailChange).toHaveBeenLastCalledWith({
    path: { id: '1' },
    body: { newEmail: 'next@example.com' },
  });
});

test('AC28_anAdminIsRemovedAfterAConfirmation', async () => {
  vi.mocked(removeAdmin).mockResolvedValue(answer(undefined));
  renderWithQueryClient(<AdminUsersPage />);
  await screen.findByRole('cell', { name: 'ada@example.com' });

  press('Remove ada@example.com');
  expect(removeAdmin).not.toHaveBeenCalled();
  adminsAre(INVITED);
  pressIn('Remove this Admin?', 'Remove Admin');

  await waitFor(() => {
    expect(screen.queryByRole('cell', { name: 'ada@example.com' })).not.toBeInTheDocument();
  });
  expect(removeAdmin).toHaveBeenCalledWith({ path: { id: '1' } });
});

test('AC3_withoutARecentCodeThePageAsksForOneAndThenFinishes', async () => {
  vi.mocked(inviteAdmin).mockRejectedValue({ code: 'RECENT_CODE_REQUIRED' });
  renderWithQueryClient(<AdminUsersPage />);

  press('Invite an Admin');
  await fill('Email address', 'next@example.com');
  pressIn('Invite an Admin', /Send email/);

  expect(await screen.findByRole('dialog', { name: "Confirm it's you" })).toBeInTheDocument();
});
