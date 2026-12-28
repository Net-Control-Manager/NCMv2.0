import { QueryClientProvider } from '@tanstack/react-query';
import { act, fireEvent, render, screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { getSession, type SessionResponse } from '../api';
import { ProtectedRoute } from './ProtectedRoute';
import { createQueryClient } from './queryClient';

vi.mock('../api');

beforeEach(() => {
  vi.mocked(getSession).mockReset();
});

function visitorIs(visitor: SessionResponse['visitor'], owedStep: SessionResponse['owedStep']) {
  vi.mocked(getSession).mockResolvedValue({
    data: { visitor, owedStep, secondStepMethods: [], areEmailCodesBlocked: false },
    request: new Request('https://ncm.test'),
    response: new Response(),
  });
}

function open(path: string) {
  const queryClient = createQueryClient();
  const router = createMemoryRouter(
    [
      { path: '/login', element: <p>User login</p> },
      { path: '/admin/login', element: <p>Admin login</p> },
      {
        element: <ProtectedRoute account="USER" />,
        children: [{ path: '/account', element: <p>Account page</p> }],
      },
      {
        element: <ProtectedRoute account="ADMIN" />,
        children: [{ path: '/admin/keys', element: <p>Keys page</p> }],
      },
    ],
    { initialEntries: [path] },
  );
  render(
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
  return queryClient;
}

test.each([
  ['/account', 'GUEST', 'NONE', 'User login'],
  ['/account', 'STATION', 'NONE', 'User login'],
  ['/account', 'ADMIN', 'NONE', 'User login'],
  ['/account', 'USER', 'SECOND_FACTOR', 'User login'],
  ['/account', 'USER', 'NONE', 'Account page'],
  ['/admin/keys', 'GUEST', 'NONE', 'Admin login'],
  ['/admin/keys', 'STATION', 'NONE', 'Admin login'],
  ['/admin/keys', 'USER', 'NONE', 'Admin login'],
  ['/admin/keys', 'ADMIN', 'SECOND_FACTOR', 'Admin login'],
  ['/admin/keys', 'ADMIN', 'ADMIN_SETUP', 'Admin login'],
  ['/admin/keys', 'ADMIN', 'NONE', 'Keys page'],
] as const)('AC20_opening %s as %s who owes %s shows: %s', async (path, visitor, step, page) => {
  visitorIs(visitor, step);

  open(path);

  expect(await screen.findByText(page)).toBeInTheDocument();
  expect(getSession).toHaveBeenCalledTimes(1);
});

test.each(['UNAUTHORIZED', 'SECOND_FACTOR_REQUIRED'])(
  'AC20_a %s answer sends a visitor whose session ended to log in',
  async (code) => {
    visitorIs('ADMIN', 'NONE');
    const queryClient = open('/admin/keys');
    await screen.findByText('Keys page');
    visitorIs('GUEST', 'NONE');

    await act(() =>
      queryClient
        .query({ queryKey: ['keys'], queryFn: vi.fn().mockRejectedValue({ code }) })
        .catch(() => undefined),
    );

    expect(await screen.findByText('Admin login')).toBeInTheDocument();
  },
);

test('says so when the session cannot be loaded, and can try again', async () => {
  vi.mocked(getSession).mockRejectedValue({ code: 'INTERNAL_SERVER_ERROR' });
  open('/account');
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');

  visitorIs('USER', 'NONE');
  fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

  expect(await screen.findByText('Account page')).toBeInTheDocument();
});
