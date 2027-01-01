import { QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeAll, beforeEach, expect, test, vi } from 'vitest';
import { getAccount, getSession, listKeyStatuses, logOut, startTotp } from '../api';
import { readFirstTheme } from '../lib/theme';
import { loadPages } from '../testing/loadPages';
import { answer, visitorIs } from '../testing/mockedApi';
import { createQueryClient } from './queryClient';
import { routes } from './routes';

vi.mock('../api');

beforeAll(() => loadPages(routes));

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(listKeyStatuses).mockResolvedValue(answer([]));
  vi.mocked(logOut).mockResolvedValue(answer(undefined));
  vi.mocked(startTotp).mockResolvedValue(
    answer({ secret: 'ABCDEFGH', setupUri: 'otpauth://totp/NCM', needsNewPassword: true }),
  );
});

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
  const queryClient = open('/admin/config/keys');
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

test('AC18_loggingOutRemovesTheThemeOfTheAccountFromTheBrowserAtOnce', async () => {
  visitorIs('USER');
  vi.mocked(getAccount).mockResolvedValue(answer({ email: 'user@example.com', isDarkMode: true }));
  open('/');
  await waitFor(() => {
    expect(readFirstTheme()).toBe('night');
  });
  vi.mocked(getSession).mockRejectedValue(new Error('offline'));

  fireEvent.click(await screen.findByRole('button', { name: 'Log out' }));

  await waitFor(() => {
    expect(readFirstTheme()).toBe('day');
  });
  expect(localStorage).toHaveLength(0);
});

test('says so when the logout fails', async () => {
  visitorIs('ADMIN', 'NONE');
  vi.mocked(logOut).mockRejectedValue(new Error('offline'));
  open('/admin/config/keys');

  fireEvent.click(await screen.findByRole('button', { name: 'Log out' }));

  expect(await screen.findByRole('alert')).toHaveTextContent('You are still logged in. Try again.');
  expect(screen.getByRole('heading', { name: 'External Service Keys' })).toBeInTheDocument();
});

test('an Admin who still owes a code can log out', async () => {
  visitorIs('ADMIN', 'SECOND_FACTOR');
  open('/admin/login');

  expect(await screen.findByRole('button', { name: 'Log out' })).toBeInTheDocument();
});

test('AC11_aUserCanLogOut', async () => {
  visitorIs('USER');
  open('/');
  const logOutButton = await screen.findByRole('button', { name: 'Log out' });
  visitorIs('GUEST');

  fireEvent.click(logOutButton);

  expect(await screen.findByRole('link', { name: /Log In/ })).toBeInTheDocument();
  expect(logOut).toHaveBeenCalledTimes(1);
});

test.each([
  ['GUEST', 'NONE', 'Password'],
  ['STATION', 'NONE', 'Password'],
  ['ADMIN', 'ADMIN_SETUP', 'First name'],
] as const)('no logout is offered to %s who owes %s', async (visitor, owedStep, field) => {
  visitorIs(visitor, owedStep);
  open('/admin/login');

  await screen.findByLabelText(field);

  expect(screen.queryByRole('button', { name: 'Log out' })).not.toBeInTheDocument();
});
