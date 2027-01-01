import { screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  type AdminResponse,
  changeAdmin,
  getOwnAdmin,
  requestAdminEmailChange,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { AdminAccountPage } from './AdminAccountPage';

vi.mock('../../../api');

const OWN: AdminResponse = {
  id: '1',
  email: 'ada@example.com',
  firstName: 'Ada',
  lastName: 'Lovelace',
  isSetupComplete: true,
  isOwner: true,
};

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN');
  vi.mocked(getOwnAdmin).mockResolvedValue(answer(OWN));
  renderWithQueryClient(
    <MemoryRouter>
      <AdminAccountPage />
    </MemoryRouter>,
  );
});

test('AC1_AC28_ownersChangeTheirNameAndPhoneNumber', async () => {
  vi.mocked(changeAdmin).mockResolvedValue(answer(OWN));

  await fill('First name', 'Augusta');
  await fill('Phone number', '+1 402 555 0100');
  press(/Save/);

  expect(await screen.findByText('Your changes are saved.')).toBeInTheDocument();
  expect(changeAdmin).toHaveBeenCalledWith({
    path: { id: '1' },
    body: { firstName: 'Augusta', lastName: 'Lovelace', phoneNumber: '+1 402 555 0100' },
  });
});

test('AC1_AC28_ownersChangeTheirAddressWithALink', async () => {
  vi.mocked(requestAdminEmailChange).mockResolvedValue(answer(undefined));

  await fill('New email address', 'next@example.com');
  press(/Send link/);

  expect(await screen.findByText(/A link is on its way to next@example\.com/)).toBeInTheDocument();
  expect(requestAdminEmailChange).toHaveBeenCalledWith({
    path: { id: '1' },
    body: { newEmail: 'next@example.com' },
  });
});

test('AC1_thePasswordIsChangedWithALink', async () => {
  expect(await screen.findByRole('link', { name: 'Choose a new password' })).toHaveAttribute(
    'href',
    '/admin/password-reset',
  );
});
