import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, type RouteObject, RouterProvider } from 'react-router';
import { expect, test, vi } from 'vitest';
import { getAccount } from '../api';
import { answer, visitorIs } from '../testing/mockedApi';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { routes } from './routes';

vi.mock('../api');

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
  ['/account/confirm-email#a-token', 'Change your email address'],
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
  vi.spyOn(console, 'error').mockImplementation(() => undefined);
  visitorIs('GUEST');

  open('/nowhere');

  expect(await screen.findByRole('alert')).toHaveTextContent('This page could not be loaded.');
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
