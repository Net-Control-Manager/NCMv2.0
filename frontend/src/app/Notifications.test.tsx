import { act, fireEvent, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { searchSystemErrors } from '../api';
import { answer } from '../testing/mockedApi';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { Notifications } from './Notifications';

vi.mock('../api');

const LATEST = ['W1TST', 'W2TST'].map((subject, id) => ({
  id,
  kind: 'ADDRESS_LOOKUP_FAILED' as const,
  subject,
  occurrences: 1,
  lastAt: '2026-12-29T18:00:00Z',
  isSolved: false,
}));

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(searchSystemErrors).mockResolvedValue(
    answer({ content: LATEST, page: { number: 0, size: 10, totalElements: 12, totalPages: 2 } }),
  );
});

function renderNotifications() {
  return renderWithQueryClient(
    <MemoryRouter>
      <Notifications />
    </MemoryRouter>,
  );
}

test('AC23_theButtonShowsTheNumberOfOpenErrorsAndOpensTheLatestTen', async () => {
  renderNotifications();

  fireEvent.click(await screen.findByRole('button', { name: 'Notifications, open errors: 12' }));

  const popup = within(await screen.findByRole('dialog', { name: 'Notifications' }));
  expect(popup.getAllByRole('listitem')).toHaveLength(2);
  expect(popup.getByText('W1TST')).toBeInTheDocument();
  expect(popup.getByRole('link', { name: 'All errors' })).toHaveAttribute(
    'href',
    '/admin/logs/error',
  );
  expect(searchSystemErrors).toHaveBeenCalledWith(
    expect.objectContaining({
      body: { text: '', isSolved: false },
      query: { size: 10, sort: ['lastAt,desc'] },
    }),
  );
});

/** A timer on every page would keep the session of an Admin alive (owner decision 3). */
test('AC23_theNotificationsAreNeverRefreshedByATimer', async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  renderNotifications();
  await screen.findByRole('button', { name: 'Notifications, open errors: 12' });

  await act(() => vi.advanceTimersByTimeAsync(60_000));

  expect(searchSystemErrors).toHaveBeenCalledTimes(1);
  vi.useRealTimers();
});
