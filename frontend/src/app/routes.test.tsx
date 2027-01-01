import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, type RouteObject, RouterProvider } from 'react-router';
import { beforeAll, expect, test, vi } from 'vitest';
import {
  enterSecondFactor,
  getAccount,
  getGroupInvitations,
  getGroups,
  logIn,
  logOut,
} from '../api';
import { fill, press } from '../testing/form';
import { answer, visitorIs } from '../testing/mockedApi';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { routes } from './routes';

vi.mock('../api');

/** Loads every page once. The first time, each is compiled, which can take longer than a test waits. */
async function loadPages(pages: RouteObject[]): Promise<void> {
  await Promise.all(
    pages.map(async ({ lazy, children = [] }) => {
      if (typeof lazy === 'function') await lazy();
      await loadPages(children);
    }),
  );
}

beforeAll(() => loadPages(routes));

function open(path: string) {
  const router = createMemoryRouter(routes, { initialEntries: [path] });
  renderWithQueryClient(<RouterProvider router={router} />);
}

const PUBLIC_PAGES = [
  ['/', 'Welcome to Net Control Manager 2.0'],
  ['/login', 'Log in'],
  ['/admin/login', 'Admin login'],
  ['/signup', 'Sign up'],
  ['/signup/confirm#a-token', 'Sign up'],
  ['/password-reset', 'Reset your password'],
  ['/password-reset/confirm#a-token', 'Reset your password'],
  ['/admin/password-reset', 'Reset your Admin password'],
  ['/admin/invitation#a-token', 'Become an Admin'],
  ['/admin/confirm-email#a-token', 'Change your Admin email address'],
  ['/nets/sample', 'NCM Development Chat (2025-11-02 @ 13:42 CDT)'],
  ['/account', 'Log in'],
  ['/groups', 'Log in'],
  ['/groups/0b0e7a52-94a2-4a55-9a4c-2f2f9a5f0b11/managers', 'Log in'],
  ['/groups/0b0e7a52-94a2-4a55-9a4c-2f2f9a5f0b11/templates/new', 'Log in'],
  ['/account/confirm-email#a-token', 'Change your email address'],
  ['/nowhere', "This page doesn't exist"],
  ['/admin/nowhere', "This page doesn't exist"],
] as const;

test.each(PUBLIC_PAGES)('%s shows the page "%s"', async (path, title) => {
  visitorIs('GUEST');

  open(path);

  expect(await screen.findByRole('heading', { level: 1, name: title })).toBeInTheDocument();
});

test.each(PUBLIC_PAGES)('A2B1_AC1_%s has the NCM header', async (path, title) => {
  visitorIs('GUEST');

  open(path);

  await screen.findByRole('heading', { level: 1, name: title });
  const header = within(screen.getByRole('banner'));
  expect(header.getByRole('navigation', { name: 'NCM pages' })).toBeInTheDocument();
});

test('A2B1_AC1_anAddressThatDoesNotExistHasTheNcmHeaderToo', async () => {
  visitorIs('GUEST');

  open('/nowhere');

  expect(await screen.findByRole('link', { name: 'Go to the home page' })).toBeInTheDocument();
  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  expect(screen.getByRole('navigation', { name: 'NCM pages' })).toBeInTheDocument();
});

test('AC14_aLoggedInUserReachesTheirAccountFromTheHeader', async () => {
  visitorIs('USER');
  vi.mocked(getAccount).mockResolvedValue(answer({ email: 'user@example.com' }));
  open('/');

  const header = within(await screen.findByRole('banner'));
  fireEvent.click(await header.findByRole('link', { name: 'My Account' }));

  expect(await screen.findByRole('heading', { level: 1, name: 'My Account' })).toBeInTheDocument();
});

test('A32_AC2_aLoggedInUserReachesTheirGroupsFromTheHeader', async () => {
  visitorIs('USER');
  vi.mocked(getGroups).mockResolvedValue(answer([]));
  vi.mocked(getGroupInvitations).mockResolvedValue(answer([]));
  open('/');

  const header = within(await screen.findByRole('banner'));
  fireEvent.click(await header.findByRole('link', { name: 'My Groups' }));

  expect(await screen.findByRole('heading', { level: 1, name: 'My Groups' })).toBeInTheDocument();
});

test('A32_AC11_someoneWhoOpensMyGroupsFromAnEmailGetsThereAfterTheLogin', async () => {
  visitorIs('GUEST');
  vi.mocked(logIn).mockResolvedValue(answer(undefined));
  vi.mocked(getGroups).mockResolvedValue(answer([]));
  vi.mocked(getGroupInvitations).mockResolvedValue(answer([]));
  open('/groups');
  await fill('Email address', 'user@example.com');
  await fill('Password', 'secret password');
  visitorIs('USER', 'SECOND_FACTOR', ['TOTP']);
  press(/Log in/);
  await screen.findByRole('heading', { name: 'Enter your code' });
  vi.mocked(enterSecondFactor).mockResolvedValue(answer(undefined));
  visitorIs('USER');

  await fill('Code from your app', '123456');
  press(/Continue/);

  expect(await screen.findByRole('heading', { level: 1, name: 'My Groups' })).toBeInTheDocument();
});

test('A32_AC11_afterALogoutTheNextPersonStartsAtTheHomePage', async () => {
  visitorIs('USER');
  vi.mocked(logOut).mockResolvedValue(answer(undefined));
  vi.mocked(logIn).mockResolvedValue(answer(undefined));
  vi.mocked(getGroups).mockResolvedValue(answer([]));
  vi.mocked(getGroupInvitations).mockResolvedValue(answer([]));
  open('/groups');
  await screen.findByRole('heading', { level: 1, name: 'My Groups' });
  visitorIs('GUEST');
  press('Log out');
  await fill('Email address', 'next@example.com');
  await fill('Password', 'secret password');
  visitorIs('USER');

  press(/Log in/);

  expect(
    await screen.findByRole('heading', { level: 1, name: /Welcome to Net Control/ }),
  ).toBeInTheDocument();
});

test.each([
  ['GUEST', 'NONE'],
  ['USER', 'SECOND_FACTOR'],
  ['ADMIN', 'NONE'],
] as const)('no account page is offered to %s who owes %s', async (visitor, owedStep) => {
  visitorIs(visitor, owedStep);
  open('/admin/password-reset');

  await screen.findByRole('heading', { level: 1 });
  await waitFor(() => {
    expect(screen.getByRole('switch')).toBeEnabled();
  });

  expect(screen.queryByRole('link', { name: 'My Account' })).not.toBeInTheDocument();
});

test('says so when a page cannot be loaded', async () => {
  vi.spyOn(console, 'error').mockImplementation(() => undefined);
  const layout = {
    ...routes[0],
    children: [{ path: '/', lazy: () => Promise.reject(new Error('gone')) }],
  };
  renderWithQueryClient(<RouterProvider router={createMemoryRouter([layout as RouteObject])} />);

  expect(await screen.findByRole('button', { name: 'Load again' })).toBeInTheDocument();
});
