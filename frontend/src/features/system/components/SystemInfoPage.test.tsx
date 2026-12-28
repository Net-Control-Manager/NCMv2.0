import { screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { getSystemInfo } from '../../../api';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { SystemInfoPage } from './SystemInfoPage';

vi.mock('../../../api');

beforeEach(() => {
  visitorIs('GUEST');
  vi.mocked(getSystemInfo).mockResolvedValue(answer({ name: 'NCM', version: '1.2.3' }));
});

function openHomePage() {
  renderWithQueryClient(
    <MemoryRouter>
      <SystemInfoPage />
    </MemoryRouter>,
  );
}

test('shows the version from the API', async () => {
  openHomePage();

  expect(await screen.findByText('Version 1.2.3')).toBeInTheDocument();
});

test('says so when the version cannot be loaded', async () => {
  vi.mocked(getSystemInfo).mockRejectedValue(new Error('offline'));

  openHomePage();

  expect(await screen.findByRole('alert')).toHaveTextContent('The version could not be loaded.');
});

test('offers a guest to log in and to sign up', async () => {
  openHomePage();

  expect(await screen.findByRole('link', { name: /Log in/ })).toHaveAttribute('href', '/login');
  expect(screen.getByRole('link', { name: 'Sign up' })).toHaveAttribute('href', '/signup');
});

test('offers a User who still owes a code to log in', async () => {
  visitorIs('USER', 'SECOND_FACTOR', ['TOTP']);

  openHomePage();

  expect(await screen.findByRole('link', { name: /Log in/ })).toBeInTheDocument();
});

test.each(['USER', 'ADMIN'] as const)('offers no login to a logged-in %s', async (visitor) => {
  visitorIs(visitor);

  openHomePage();

  await screen.findByText('Version 1.2.3');
  expect(screen.queryByRole('link')).not.toBeInTheDocument();
});
