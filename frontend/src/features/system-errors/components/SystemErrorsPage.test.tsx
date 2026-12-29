import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import {
  getSystemError,
  searchSystemErrors,
  solveSystemError,
  type SystemErrorSummaryResponse,
} from '../../../api';
import { press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { pageOf } from '../../../testing/pages';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { SystemErrorsPage } from './SystemErrorsPage';

vi.mock('../../../api');

const FAILED_UPDATE: SystemErrorSummaryResponse = {
  id: 7,
  kind: 'STATION_UPDATE_FAILED',
  subject: 'W1TST',
  occurrences: 3,
  lastAt: '2026-12-29T18:00:00Z',
  isSolved: false,
};

function errorsAre(...errors: SystemErrorSummaryResponse[]) {
  vi.mocked(searchSystemErrors).mockResolvedValue(answer(pageOf(errors)));
}

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN');
  errorsAre(FAILED_UPDATE);
  vi.mocked(getSystemError).mockResolvedValue(
    answer({
      ...FAILED_UPDATE,
      firstAt: FAILED_UPDATE.lastAt,
      detail: "The address wasn't found.",
    }),
  );
  vi.mocked(solveSystemError).mockResolvedValue(answer(undefined));
});

afterEach(() => {
  vi.useRealTimers();
});

test('AC22_thePageShowsTheOpenErrorsAndOpensOne', async () => {
  renderWithQueryClient(<SystemErrorsPage />);

  expect(await screen.findByRole('cell', { name: 'Station update failed' })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'W1TST' })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: '3' })).toBeInTheDocument();
  expect(searchSystemErrors).toHaveBeenLastCalledWith(
    expect.objectContaining({
      body: { text: '', isSolved: false },
      query: { page: 0, sort: ['lastAt,desc'] },
    }),
  );

  press('Open');

  const dialog = within(await screen.findByRole('dialog', { name: 'Error' }));
  expect(await dialog.findByText("The address wasn't found.")).toBeInTheDocument();
});

test('AC22_solvedErrorsAreShownOnRequestAndCannotBeSolvedAgain', async () => {
  renderWithQueryClient(<SystemErrorsPage />);
  await screen.findByRole('button', { name: 'Mark as solved' });
  errorsAre({ ...FAILED_UPDATE, isSolved: true });

  fireEvent.change(screen.getByRole('combobox', { name: 'Status' }), {
    target: { value: 'solved' },
  });

  expect(await screen.findByRole('cell', { name: 'Solved' })).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Mark as solved' })).not.toBeInTheDocument();
  expect(searchSystemErrors).toHaveBeenLastCalledWith(
    expect.objectContaining({ body: { text: '', isSolved: true } }),
  );
});

test('AC22_anErrorIsMarkedAsSolvedAfterAConfirmation', async () => {
  renderWithQueryClient(<SystemErrorsPage />);
  await screen.findByRole('cell', { name: 'W1TST' });
  press('Mark as solved');
  const dialog = within(screen.getByRole('dialog', { name: 'Mark this error as solved?' }));
  expect(solveSystemError).not.toHaveBeenCalled();
  errorsAre();

  fireEvent.click(dialog.getByRole('button', { name: 'Mark as solved' }));

  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
  expect(solveSystemError).toHaveBeenCalledWith({ path: { id: 7 } });
  expect(screen.queryByRole('cell', { name: 'W1TST' })).not.toBeInTheDocument();
});

test('AC24_theListRefreshesEvery10SecondsWithoutClosingAnOpenedError', async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  renderWithQueryClient(<SystemErrorsPage />);
  await screen.findByRole('cell', { name: 'W1TST' });
  press('Open');
  await screen.findByText("The address wasn't found.");
  errorsAre({ ...FAILED_UPDATE, id: 8, subject: 'W2TST' });

  await act(() => vi.advanceTimersByTimeAsync(10_000));

  expect(await screen.findByText('W2TST')).toBeInTheDocument();
  expect(screen.getByText("The address wasn't found.")).toBeInTheDocument();
});
