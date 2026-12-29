import { fireEvent, screen, waitFor } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import { type AdminResponse, changeAdmin, searchAdmins } from '../../../api';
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
};
const INVITED: AdminResponse = { id: '2', email: 'new@example.com', isSetupComplete: false };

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
});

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
