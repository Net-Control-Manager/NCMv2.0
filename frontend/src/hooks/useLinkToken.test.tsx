import { act, screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { routes } from '../app/routes';
import { press } from '../testing/form';
import { visitorIs } from '../testing/mockedApi';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';

vi.mock('../api');

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('GUEST');
});

/** Opens a link from an email in the whole app, until its secret is out of the address. */
async function openLink(search: string) {
  const router = createMemoryRouter(routes, {
    initialEntries: ['/login', `/signup/confirm${search}#the-secret`],
  });
  renderWithQueryClient(<RouterProvider router={router} />);
  await waitFor(() => {
    expect(router.state.location.hash).toBe('');
  });
  return router;
}

/** The page behind the popup still has the secret: it asks for the new password. */
async function closePopup() {
  await screen.findByRole('dialog', { name: 'Welcome to NCM!' });
  press('Close');
  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
  expect(screen.getByLabelText('New password')).toBeInTheDocument();
}

test('AC6_aLinkWithASecretKeepsTheRestOfItsAddress', async () => {
  const router = await openLink('?signin');

  expect(router.state.location.search).toBe('?signin');
  await closePopup();
});

test.each(['', '?signin'])(
  'AC6_noHistoryEntryHoldsTheSecretOfALinkWith "%s" after the popup opened and closed',
  async (search) => {
    const router = await openLink(search);
    const addresses: string[] = [];
    router.subscribe(({ location }) => {
      addresses.push(`${location.pathname}${location.search}${location.hash}`);
    });

    if (!search) press('Sign in');
    await closePopup();
    // Through the whole history: to the page before the link, and forward again.
    for (const step of [-1, 1, 1]) await act(() => router.navigate(step));

    expect(addresses).toContain('/login');
    expect(addresses).toContain('/signup/confirm');
    expect(addresses.join()).not.toContain('the-secret');
  },
);
