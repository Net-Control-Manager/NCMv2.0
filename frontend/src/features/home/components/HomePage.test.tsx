import { fireEvent, screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { getSystemInfo } from '../../../api';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { HomePage } from './HomePage';

vi.mock('../../../api');

beforeEach(() => {
  visitorIs('GUEST');
  vi.mocked(getSystemInfo).mockResolvedValue(answer({ name: 'NCM', version: '1.2.3' }));
});

function openHomePage() {
  const router = createMemoryRouter([{ path: '/', element: <HomePage /> }]);
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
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

test('AC5_theBannerLeadsToTheGroupWithoutTellingItWhereTheVisitorCameFrom', () => {
  openHomePage();

  expect(
    screen.getByRole('heading', { level: 1, name: 'Welcome to Net Control Manager 2.0' }),
  ).toBeInTheDocument();
  const link = screen.getByRole('link', { name: 'join our Groups.IO page HERE' });
  expect(link).toHaveAttribute('href', 'https://groups.io/g/NCM/topics');
  expect(link).toHaveAttribute('target', '_blank');
  expect(link).toHaveAttribute('rel', 'noopener noreferrer');
});

test('AC3_tilesOfPagesThatDoNotExistYetCannotBeOpened', async () => {
  openHomePage();
  await screen.findByRole('button', { name: 'Sign in to NCM' });

  const tiles = screen.getAllByRole('listitem');
  expect(tiles.map((tile) => tile.textContent)).toEqual([
    'Start a New Net coming later',
    'Find a Net by Number coming later',
    'How to Use NCM coming later',
    'Sign in to NCM',
  ]);
  for (const tile of tiles.slice(0, 3)) {
    expect(tile.querySelector('a, button')).toBeNull();
  }
});

test('AC5_aGuestOpensTheSignInPopupAndCanSignUp', async () => {
  const router = openHomePage();

  fireEvent.click(await screen.findByRole('button', { name: 'Sign in to NCM' }));

  await waitFor(() => {
    expect(router.state.location.search).toBe('?signin');
  });
  expect(screen.getByRole('link', { name: 'Sign up' })).toHaveAttribute('href', '/signup');
});

test.each([
  ['STATION', 'NONE', 'Sign in to NCM', '/login'],
  ['USER', 'SECOND_FACTOR', 'Sign in to NCM', '/login'],
  ['USER', 'NONE', 'My Account', '/account'],
  ['ADMIN', 'SECOND_FACTOR', 'Sign in to NCM', '/admin/login'],
  ['ADMIN', 'ADMIN_SETUP', 'Sign in to NCM', '/admin/login'],
  ['ADMIN', 'NONE', 'Admin portal', '/admin'],
] as const)('AC5_theFourthTileFits %s who owes %s', async (visitor, owedStep, label, path) => {
  visitorIs(visitor, owedStep);

  openHomePage();

  expect(await screen.findByRole('link', { name: label })).toHaveAttribute('href', path);
});

test.each(['USER', 'ADMIN'] as const)(
  'offers no way to sign in or sign up to a logged-in %s',
  async (visitor) => {
    visitorIs(visitor);

    openHomePage();

    await screen.findByText('Version 1.2.3');
    await waitFor(() => {
      expect(screen.getAllByRole('listitem')).toHaveLength(4);
    });
    expect(screen.queryByText(/(log|sign) ?(in|up)/i)).not.toBeInTheDocument();
  },
);
