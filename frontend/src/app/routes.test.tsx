import { screen } from '@testing-library/react';
import { createMemoryRouter, type RouteObject, RouterProvider } from 'react-router';
import { expect, test, vi } from 'vitest';
import { visitorIs } from '../testing/mockedApi';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { routes } from './routes';

vi.mock('../api');

function open(path: string) {
  const router = createMemoryRouter(routes, { initialEntries: [path] });
  renderWithQueryClient(<RouterProvider router={router} />);
}

test.each([
  ['/', 'NCM'],
  ['/login', 'Log in'],
  ['/admin/login', 'Admin login'],
  ['/signup', 'Sign up'],
  ['/signup/confirm#a-token', 'Sign up'],
  ['/password-reset', 'Reset your password'],
  ['/password-reset/confirm#a-token', 'Reset your password'],
  ['/admin/password-reset', 'Reset your Admin password'],
])('%s shows the page "%s"', async (path, title) => {
  visitorIs('GUEST');

  open(path);

  expect(await screen.findByRole('heading', { level: 1, name: title })).toBeInTheDocument();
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
