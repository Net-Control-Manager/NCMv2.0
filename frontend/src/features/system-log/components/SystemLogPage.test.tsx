import { focusManager } from '@tanstack/react-query';
import { act, fireEvent, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import {
  getSystemLogLine,
  searchSystemLog,
  type SystemLogResponse,
  type SystemLogSummaryResponse,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { pageOf } from '../../../testing/pages';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { SystemLogPage } from './SystemLogPage';

vi.mock('../../../api');

const LINE: SystemLogSummaryResponse = {
  id: 7,
  loggedAt: '2026-12-29T18:00:00Z',
  level: 'ERROR',
  source: 'com.ncm.app.service.SomeService',
  firstLine: 'Something failed',
};
const WHOLE_LINE: SystemLogResponse = {
  id: 7,
  loggedAt: LINE.loggedAt,
  level: 'ERROR',
  source: LINE.source,
  text: 'Something failed\n\tat a frame',
};

function linesAre(...lines: SystemLogSummaryResponse[]) {
  vi.mocked(searchSystemLog).mockResolvedValue(answer(pageOf(lines, 0, 3)));
}

async function pass(seconds: number) {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000));
}

beforeEach(() => {
  vi.resetAllMocks();
  vi.useFakeTimers({ shouldAdvanceTime: true });
  visitorIs('ADMIN');
  linesAre(LINE);
  vi.mocked(getSystemLogLine).mockResolvedValue(answer(WHOLE_LINE));
});

afterEach(() => {
  focusManager.setFocused(undefined);
  vi.useRealTimers();
});

test('AC20_thePageShowsTheNewestLinesFirstAndOpensOne', async () => {
  renderWithQueryClient(<SystemLogPage />);

  expect(await screen.findByRole('cell', { name: 'Something failed' })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'Error' })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'SomeService' })).toBeInTheDocument();
  expect(searchSystemLog).toHaveBeenLastCalledWith(
    expect.objectContaining({ body: { text: '' }, query: { page: 0, sort: ['loggedAt,desc'] } }),
  );

  press('Open');

  const dialog = within(await screen.findByRole('dialog', { name: 'Log line' }));
  expect(await dialog.findByText(/at a frame/)).toBeInTheDocument();
  expect(dialog.getByText(/com\.ncm\.app\.service\.SomeService/)).toBeInTheDocument();
});

test('AC24_theListRefreshesEvery10SecondsAndKeepsFiltersPageAndTheOpenedLine', async () => {
  renderWithQueryClient(<SystemLogPage />);
  await fill('Source or text', 'failed');
  press(/Search/);
  fireEvent.change(screen.getByRole('combobox', { name: 'Level' }), { target: { value: 'ERROR' } });
  await pass(1);
  press('Next');
  await pass(1);
  press('Open');
  await pass(1);
  linesAre({ ...LINE, id: 8, firstLine: 'A newer line' });
  const callsBefore = vi.mocked(searchSystemLog).mock.calls.length;

  await pass(10);

  expect(vi.mocked(searchSystemLog).mock.calls.length).toBe(callsBefore + 1);
  expect(searchSystemLog).toHaveBeenLastCalledWith(
    expect.objectContaining({
      body: { text: 'failed', level: 'ERROR' },
      query: { page: 1, sort: ['loggedAt,desc'] },
    }),
  );
  expect(screen.getByText('A newer line')).toBeInTheDocument();
  expect(screen.queryByRole('cell', { name: 'Something failed', hidden: true })).toBeNull();
  expect(within(screen.getByRole('dialog')).getByText(/at a frame/)).toBeInTheDocument();
});

test('AC24_aHiddenTabDoesNotRefreshUntilItIsVisibleAgain', async () => {
  renderWithQueryClient(<SystemLogPage />);
  await pass(1);
  act(() => {
    focusManager.setFocused(false);
  });
  const callsBefore = vi.mocked(searchSystemLog).mock.calls.length;

  await pass(60);
  expect(vi.mocked(searchSystemLog).mock.calls.length).toBe(callsBefore);

  act(() => {
    focusManager.setFocused(true);
  });
  await pass(1);
  expect(vi.mocked(searchSystemLog).mock.calls.length).toBe(callsBefore + 1);
});
