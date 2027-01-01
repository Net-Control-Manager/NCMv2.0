import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeAll, beforeEach, expect, test, vi } from 'vitest';
import { routes } from '../app/routes';
import { readLinkToken, takeLinkTokenFromAddress } from '../lib/linkToken';
import { press } from '../testing/form';
import { loadPages } from '../testing/loadPages';
import { visitorIs } from '../testing/mockedApi';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { useDialogAddress } from './useDialogAddress';
import { useLinkToken } from './useLinkToken';

vi.mock('../api');

type Router = ReturnType<typeof createMemoryRouter>;

beforeAll(() => loadPages(routes));

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('GUEST');
});

/** Opens a link from an email in the whole app. */
function openLink(search: string) {
  const router = createMemoryRouter(routes, {
    initialEntries: ['/login', `/signup/confirm${search}#the-secret`],
  });
  renderWithQueryClient(<RouterProvider router={router} />);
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

async function waitUntilTheSecretIsGone(router: Router) {
  await waitFor(() => {
    expect(router.state.location.hash).toBe('');
  });
}

/** Every address in the history, from the page before the link to the last one. */
async function addressesInHistory(router: Router) {
  const addresses: string[] = [];
  await act(() => router.navigate('/login'));
  while (addresses.length < 10) {
    const { key, pathname, search, hash } = router.state.location;
    addresses.unshift(`${pathname}${search}${hash}`);
    await act(() => router.navigate(-1));
    if (router.state.location.key === key) break;
  }
  return addresses;
}

test('AC6_thePageGetsTheSecretThatWasTakenFromTheAddressAndOnlyOnce', async () => {
  window.history.replaceState(null, '', '/signup/confirm#the-secret');
  takeLinkTokenFromAddress();
  const router = createMemoryRouter(routes, { initialEntries: ['/signup/confirm'] });
  renderWithQueryClient(<RouterProvider router={router} />);

  expect(await screen.findByLabelText('New password')).toBeInTheDocument();
  expect(readLinkToken()).toBe('');
  expect(router.state.location.hash).toBe('');
});

test('AC6_aLinkWithASecretKeepsTheRestOfItsAddress', async () => {
  const router = openLink('?signin');

  await waitUntilTheSecretIsGone(router);

  expect(router.state.location.search).toBe('?signin');
  await closePopup();
});

test.each(['', '?signin'])(
  'AC6_noHistoryEntryHoldsTheSecretOfALinkWith "%s" after the popup opened and closed',
  async (search) => {
    const router = openLink(search);
    if (!search) fireEvent.click(await screen.findByRole('button', { name: 'Sign in' }));
    await closePopup();
    await waitUntilTheSecretIsGone(router);

    expect(await addressesInHistory(router)).toEqual(['/login', '/signup/confirm', '/login']);
  },
);

/** A page opened by a link, and its dialog as the page knew it each time that it was drawn. */
function openLinkPage() {
  const dialogs: ReturnType<typeof useDialogAddress>[] = [];
  function LinkPage({ onRender }: { onRender: (dialog: (typeof dialogs)[number]) => void }) {
    useLinkToken();
    onRender(useDialogAddress('signin'));
    return null;
  }
  const page = <LinkPage onRender={(dialog) => dialogs.push(dialog)} />;
  const router = createMemoryRouter([{ path: '*', element: page }], {
    initialEntries: ['/login', '/link#the-secret'],
  });
  render(<RouterProvider router={router} />);
  return { router, dialogs };
}

/** What was on the screen first still knows the address with the secret. */
async function openDialogFromTheFirstScreen({ router, dialogs }: ReturnType<typeof openLinkPage>) {
  await waitUntilTheSecretIsGone(router);
  act(() => {
    dialogs[0]?.open();
  });
  await waitUntilTheSecretIsGone(router);
}

test('AC6_aDialogOpenedWhileTheSecretIsBeingRemovedDoesNotKeepIt', async () => {
  const page = openLinkPage();

  await openDialogFromTheFirstScreen(page);

  expect(await addressesInHistory(page.router)).toEqual([
    '/login',
    '/link',
    '/link?signin',
    '/login',
  ]);
});

test('AC6_closingADialogOpenedWhileTheSecretIsBeingRemovedLeavesNoExtraHistoryEntry', async () => {
  const page = openLinkPage();
  await openDialogFromTheFirstScreen(page);

  act(() => {
    page.dialogs.at(-1)?.close();
  });
  await waitFor(() => {
    expect(page.router.state.location.search).toBe('');
  });

  expect(await addressesInHistory(page.router)).toEqual(['/login', '/link', '/login']);
});
