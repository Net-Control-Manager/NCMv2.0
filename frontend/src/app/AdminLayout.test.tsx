import { QueryClientProvider } from '@tanstack/react-query';
import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeAll, beforeEach, expect, test, vi } from 'vitest';
import { getUsedGroupTypes, listKeyStatuses, searchGroups, searchSystemLog } from '../api';
import { loadPages } from '../testing/loadPages';
import { answer, visitorIs } from '../testing/mockedApi';
import { pageOf } from '../testing/pages';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { createQueryClient } from './queryClient';
import { routes } from './routes';

vi.mock('../api');

const COMING_LATER = ['System POIs'];

beforeAll(() => loadPages(routes));

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN');
  vi.mocked(listKeyStatuses).mockResolvedValue(answer([]));
});

async function openPortal(path = '/admin/config/keys') {
  const router = createMemoryRouter(routes, { initialEntries: [path] });
  renderWithQueryClient(<RouterProvider router={router} />);
  await screen.findByRole('heading', { level: 1, name: 'External Service Keys' });
  return router;
}

test('AC1_theTopBarHasEverythingAnAdminNeedsOnEveryPage', async () => {
  await openPortal();

  const topBar = within(screen.getByRole('banner'));
  expect(topBar.getByRole('link', { name: 'NCM Admin' })).toHaveAttribute('href', '/admin');
  expect(topBar.getByRole('link', { name: 'Public site' })).toHaveAttribute('href', '/');
  expect(topBar.getByRole('link', { name: 'Your account' })).toHaveAttribute(
    'href',
    '/admin/account',
  );
  expect(topBar.getByRole('button', { name: /^Notifications/ })).toBeInTheDocument();
  expect(topBar.getByRole('switch', { name: 'Night mode' })).toBeInTheDocument();
  expect(topBar.getByRole('button', { name: 'Log out' })).toBeInTheDocument();
});

test('AC1_pagesThatDoNotExistYetAreShownButCannotBeOpened', async () => {
  await openPortal();

  const menu = within(screen.getByRole('navigation', { name: 'Admin pages' }));
  for (const label of COMING_LATER) {
    expect(menu.getByText(label)).toHaveTextContent(`${label} coming later`);
  }
  expect(menu.getAllByRole('link')).toHaveLength(11);
});

test('A37_AC7_groupsInTheMenuOpensTheList', async () => {
  vi.mocked(getUsedGroupTypes).mockResolvedValue(answer([]));
  vi.mocked(searchGroups).mockResolvedValue(answer(pageOf([])));
  const router = await openPortal();

  const menu = within(screen.getByRole('navigation', { name: 'Admin pages' }));
  fireEvent.click(menu.getByRole('link', { name: 'Groups' }));

  expect(await screen.findByRole('heading', { level: 1, name: 'Groups' })).toBeInTheDocument();
  expect(router.state.location.pathname).toBe('/admin/groups');
});

test('AC1_theMenuShowsWhichPageIsOpen', async () => {
  await openPortal();

  const menu = within(screen.getByRole('navigation', { name: 'Admin pages' }));
  expect(menu.getByRole('link', { name: 'External Service Keys' })).toHaveAttribute(
    'aria-current',
    'page',
  );
});

test('AC1_theMenuButtonOpensTheMenuAndChoosingAPageClosesIt', async () => {
  await openPortal();

  fireEvent.click(screen.getByRole('button', { name: 'Menu' }));
  const dialog = within(await screen.findByRole('dialog', { name: 'Menu' }));
  expect(dialog.getByRole('link', { name: 'Public site' })).toHaveAttribute('href', '/');
  expect(dialog.getByRole('link', { name: 'Your account' })).toBeInTheDocument();
  fireEvent.click(dialog.getByRole('link', { name: 'External Service Keys' }));

  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
});

test('AC1_anAdminOnThePublicSiteCanReturnToThePortal', async () => {
  const router = createMemoryRouter(routes, { initialEntries: ['/'] });
  renderWithQueryClient(<RouterProvider router={router} />);

  const header = within(await screen.findByRole('banner'));
  fireEvent.click(await header.findByRole('link', { name: 'Admin portal' }));

  expect(await screen.findByRole('navigation', { name: 'Admin pages' })).toBeInTheDocument();
});

test('AC29_theKeysPageHasItsNewAddress', async () => {
  const router = await openPortal();

  expect(router.state.location.pathname).toBe('/admin/config/keys');
});

test.each([
  ['GUEST', 'NONE'],
  ['USER', 'NONE'],
  ['ADMIN', 'SECOND_FACTOR'],
] as const)('AC1_%s who owes %s never sees the portal', async (visitor, owedStep) => {
  visitorIs(visitor, owedStep);
  const router = createMemoryRouter(routes, { initialEntries: ['/admin/config/keys'] });
  renderWithQueryClient(<RouterProvider router={router} />);

  await screen.findByRole('heading', { level: 1, name: 'Admin login' });

  expect(screen.queryByRole('navigation', { name: 'Admin pages' })).not.toBeInTheDocument();
  expect(listKeyStatuses).not.toHaveBeenCalled();
});

/** The 8 hours of an Admin's session end also while a log page refreshes by itself. */
test('AC24_whenTheSessionEndsALogPageLeadsToTheLoginAndStopsAsking', async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  visitorIs('ADMIN');
  vi.mocked(searchSystemLog).mockResolvedValue(answer(pageOf([])));
  const router = createMemoryRouter(routes, { initialEntries: ['/admin/logs/system'] });
  render(
    <QueryClientProvider client={createQueryClient()}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
  await screen.findByRole('heading', { level: 1, name: 'System Activities' });

  visitorIs('GUEST');
  vi.mocked(searchSystemLog).mockRejectedValue({ code: 'UNAUTHORIZED', detail: 'Log in first.' });
  await act(() => vi.advanceTimersByTimeAsync(11_000));

  expect(await screen.findByRole('heading', { level: 1, name: 'Admin login' })).toBeInTheDocument();
  const callsBefore = vi.mocked(searchSystemLog).mock.calls.length;
  await act(() => vi.advanceTimersByTimeAsync(60_000));
  expect(vi.mocked(searchSystemLog).mock.calls.length).toBe(callsBefore);
  vi.useRealTimers();
});

test('A2B1_AC4_theBarHasTheDarkLookOfTheNcmHeaderInBothModes', async () => {
  await openPortal();

  expect(screen.getByRole('banner')).toHaveAttribute('data-theme', 'night');
});
