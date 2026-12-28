import { QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { getSession, listKeyStatuses, logOut, type SessionResponse } from '../api';
import { createQueryClient } from './queryClient';
import { routes } from './routes';

vi.mock('../api');

const HTTP = { request: new Request('https://ncm.test'), response: new Response() };

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(listKeyStatuses).mockResolvedValue({ data: [], ...HTTP });
  vi.mocked(logOut).mockResolvedValue({ data: undefined, ...HTTP });
});

function visitorIs(visitor: SessionResponse['visitor'], owedStep: SessionResponse['owedStep']) {
  vi.mocked(getSession).mockResolvedValue({
    data: { visitor, owedStep, secondStepMethods: [] },
    ...HTTP,
  });
}

function open(path: string) {
  const queryClient = createQueryClient();
  render(
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={createMemoryRouter(routes, { initialEntries: [path] })} />
    </QueryClientProvider>,
  );
  return queryClient;
}

test('loggingOutForgetsWhatWasLoadedAndLeadsToTheLogin', async () => {
  visitorIs('ADMIN', 'NONE');
  const queryClient = open('/admin/external-service-keys');
  await screen.findByRole('heading', { name: 'External Service Keys' });
  await waitFor(() => {
    expect(queryClient.getQueryData(['externalServiceKeys'])).toEqual([]);
  });
  visitorIs('GUEST', 'NONE');

  fireEvent.click(screen.getByRole('button', { name: 'Log out' }));

  expect(await screen.findByLabelText('Password')).toBeInTheDocument();
  expect(logOut).toHaveBeenCalledTimes(1);
  await waitFor(() => {
    expect(queryClient.getQueryData(['externalServiceKeys'])).toBeUndefined();
  });
  expect(screen.queryByRole('button', { name: 'Log out' })).not.toBeInTheDocument();
});

test('says so when the logout fails', async () => {
  visitorIs('ADMIN', 'NONE');
  vi.mocked(logOut).mockRejectedValue(new Error('offline'));
  open('/admin/external-service-keys');

  fireEvent.click(await screen.findByRole('button', { name: 'Log out' }));

  expect(await screen.findByRole('alert')).toHaveTextContent('You are still logged in. Try again.');
  expect(screen.getByRole('heading', { name: 'External Service Keys' })).toBeInTheDocument();
});

test('an Admin who still owes a code can log out', async () => {
  visitorIs('ADMIN', 'SECOND_FACTOR');
  open('/admin/login');

  expect(await screen.findByRole('button', { name: 'Log out' })).toBeInTheDocument();
});

test.each([
  ['GUEST', 'NONE', 'Password'],
  ['ADMIN', 'ADMIN_SETUP', 'First name'],
] as const)('no logout is offered to %s who owes %s', async (visitor, owedStep, field) => {
  visitorIs(visitor, owedStep);
  open('/admin/login');

  await screen.findByLabelText(field);

  expect(screen.queryByRole('button', { name: 'Log out' })).not.toBeInTheDocument();
});
