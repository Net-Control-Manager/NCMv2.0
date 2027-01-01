import { act, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { type AdminActionResponse, searchAdminActions } from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer } from '../../../testing/mockedApi';
import { pageOf } from '../../../testing/pages';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { AdminActionsPage } from './AdminActionsPage';

vi.mock('../../../api');

const KEY_CHANGE: AdminActionResponse = {
  id: 'key-1',
  happenedAt: '2026-12-29T18:00:00Z',
  action: 'Service key changed',
  admin: 'Ada Lovelace, ada@example.com',
  subject: 'TOMTOM_API_KEY',
};

beforeEach(() => {
  vi.resetAllMocks();
  vi.useFakeTimers({ shouldAdvanceTime: true });
  vi.mocked(searchAdminActions).mockResolvedValue(answer(pageOf([KEY_CHANGE])));
});

afterEach(() => {
  vi.useRealTimers();
});

test('AC24_thePageShowsWhoDidWhatAndAlsoTheChangesToServiceKeys', async () => {
  renderWithQueryClient(<AdminActionsPage />);

  expect(await screen.findByRole('cell', { name: KEY_CHANGE.admin })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'Service key changed' })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'TOMTOM_API_KEY' })).toBeInTheDocument();
});

test('AC24_theListRefreshesEvery10SecondsAndKeepsTheSearch', async () => {
  renderWithQueryClient(<AdminActionsPage />);
  await fill('Admin or action', 'ada');
  press(/Search/);
  await act(() => vi.advanceTimersByTimeAsync(1_000));
  const callsBefore = vi.mocked(searchAdminActions).mock.calls.length;

  await act(() => vi.advanceTimersByTimeAsync(10_000));

  expect(vi.mocked(searchAdminActions).mock.calls.length).toBe(callsBefore + 1);
  expect(searchAdminActions).toHaveBeenLastCalledWith(
    expect.objectContaining({
      body: { text: 'ada' },
      query: { page: 0, sort: ['happenedAt,desc'] },
    }),
  );
});
