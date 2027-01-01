import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { getSystemInfo } from '../../../api';
import { answer } from '../../../testing/mockedApi';
import { NetClock } from './NetClock';

vi.mock('../../../api');

/** An hour and a minute behind the server. */
const WRONG_COMPUTER_TIME = new Date('2026-03-01T23:30:00.250Z');
const SERVER_TIME = 'Mon, 02 Mar 2026 00:31:00 GMT';

const LOCAL_TIME = new Intl.DateTimeFormat(undefined, { timeStyle: 'medium', hourCycle: 'h23' });

beforeEach(() => {
  vi.useFakeTimers({ now: WRONG_COMPUTER_TIME });
});

afterEach(() => {
  vi.useRealTimers();
});

function serverAnswersAt(date?: string) {
  vi.mocked(getSystemInfo).mockResolvedValue({
    ...answer({ name: 'NCM', version: '1.2.3' }),
    response: new Response(null, { headers: date ? { Date: date } : {} }),
  });
}

function openClock(
  queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } }),
) {
  const { unmount } = render(
    <QueryClientProvider client={queryClient}>
      <NetClock />
    </QueryClientProvider>,
  );
  return { queryClient, unmount };
}

function pass(milliseconds: number) {
  return act(() => vi.advanceTimersByTimeAsync(milliseconds));
}

const clock = () => screen.getByRole('timer', { name: 'Clock' });

test('AC7_theClockFollowsTheServerWithAWrongComputerClock', async () => {
  serverAnswersAt(SERVER_TIME);
  openClock();
  await pass(0);
  expect(clock()).toHaveTextContent('2026-03-02 00:31:00 UTC');
  expect(clock()).toHaveTextContent(
    `${LOCAL_TIME.format(new Date('2026-03-02T00:31:00Z'))} local time`,
  );

  await pass(1_000);
  expect(clock()).toHaveTextContent('2026-03-02 00:31:01 UTC');
  await pass(59_000);
  expect(clock()).toHaveTextContent('2026-03-02 00:32:00 UTC');
});

test('AC7_anAnswerFromTheCacheDoesNotSetTheClockBack', async () => {
  serverAnswersAt(SERVER_TIME);
  const { queryClient, unmount } = openClock();
  await pass(0);
  unmount();
  await pass(60_000);
  // From now on only the cache answers.
  vi.mocked(getSystemInfo).mockReturnValue(new Promise<never>(() => undefined));

  openClock(queryClient);

  expect(clock()).toHaveTextContent('2026-03-02 00:32:00 UTC');
});

test('AC7_aSlowAnswerShowsTheRightTimeAtOnce', async () => {
  vi.mocked(getSystemInfo).mockImplementation(
    () =>
      new Promise((resolve) => {
        setTimeout(() => {
          const response = new Response(null, { headers: { Date: SERVER_TIME } });
          resolve({ ...answer({ name: 'NCM', version: '1.2.3' }), response });
        }, 5_000);
      }) as never,
  );
  openClock();

  await pass(5_000);
  await pass(1);

  expect(clock()).toHaveTextContent('2026-03-02 00:31:00 UTC');
});

test('AC7_theClockIsRightAgainAfterTheComputersClockWasCorrected', async () => {
  serverAnswersAt(SERVER_TIME);
  openClock();
  await pass(10_000);
  expect(getSystemInfo).toHaveBeenCalledTimes(1);

  serverAnswersAt('Mon, 02 Mar 2026 00:31:11 GMT');
  vi.setSystemTime('2026-03-02T00:31:10.250Z');
  await pass(1_000);

  expect(getSystemInfo).toHaveBeenCalledTimes(2);
  expect(clock()).toHaveTextContent('2026-03-02 00:31:11 UTC');
  await pass(10_000);
  expect(clock()).toHaveTextContent('2026-03-02 00:31:21 UTC');
  expect(getSystemInfo).toHaveBeenCalledTimes(2);
});

test('AC7_thereIsNoTimeUntilTheServerAnswers', async () => {
  vi.mocked(getSystemInfo).mockReturnValue(new Promise<never>(() => undefined));
  openClock();
  await pass(5_000);

  expect(clock()).toHaveTextContent('Loading the time…');
  expect(clock()).not.toHaveTextContent(/\d/);
});

test.each(['a failed request', 'an answer without a time'])(
  'AC7_thereIsNoTimeAfter %s',
  async (answerOfTheServer) => {
    if (answerOfTheServer === 'a failed request') {
      vi.mocked(getSystemInfo).mockRejectedValue(new Error('offline'));
    } else serverAnswersAt();
    openClock();
    await pass(5_000);

    expect(clock()).toHaveTextContent('The time could not be loaded.');
    expect(clock()).not.toHaveTextContent(/\d/);
  },
);
