import { act, fireEvent, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { getSession, type SessionResponse, stopImpersonation } from '../api';
import { loadPage } from '../lib/loadPage';
import { answer } from '../testing/mockedApi';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { ImpersonationBanner } from './ImpersonationBanner';
import { LogOutButton } from './LogOutButton';

vi.mock('../api');
vi.mock('../lib/loadPage');

const IMPERSONATED: SessionResponse = {
  visitor: 'USER',
  owedStep: 'NONE',
  secondStepMethods: [],
  areEmailCodesBlocked: false,
  impersonation: { userEmail: 'user@example.com', secondsLeft: 1_800 },
};

function sessionIs(change: Partial<SessionResponse>) {
  vi.mocked(getSession).mockResolvedValue(answer({ ...IMPERSONATED, ...change }));
}

beforeEach(() => {
  vi.resetAllMocks();
  sessionIs({});
});

afterEach(() => {
  vi.useRealTimers();
});

test('AC10_theBannerNamesTheUserAndStops', async () => {
  vi.mocked(stopImpersonation).mockResolvedValue(answer(undefined));
  renderWithQueryClient(
    <>
      <ImpersonationBanner />
      <LogOutButton />
    </>,
  );
  expect(await screen.findByText('user@example.com')).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Log out' })).not.toBeInTheDocument();

  fireEvent.click(screen.getByRole('button', { name: 'Stop' }));

  await waitFor(() => {
    expect(loadPage).toHaveBeenCalledWith('/admin/users');
  });
});

test('AC10_everyoneElseSeesNoBanner', async () => {
  sessionIs({ impersonation: undefined });
  renderWithQueryClient(<ImpersonationBanner />);

  await waitFor(() => {
    expect(getSession).toHaveBeenCalled();
  });
  expect(screen.queryByRole('region')).not.toBeInTheDocument();
  expect(loadPage).not.toHaveBeenCalled();
});

test.each([
  ['ADMIN', '/admin/users'],
  ['GUEST', '/admin/login'],
] as const)('AC10_whenTheTimeIsOverThePageIsLeft (%s)', async (visitor, page) => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  renderWithQueryClient(<ImpersonationBanner />);
  await screen.findByText('user@example.com');
  sessionIs({ visitor, impersonation: undefined });

  await act(() => vi.advanceTimersByTimeAsync(1_799_000));
  expect(getSession).toHaveBeenCalledTimes(1);
  await act(() => vi.advanceTimersByTimeAsync(3_000));

  await waitFor(() => {
    expect(loadPage).toHaveBeenCalledWith(page);
  });
  expect(screen.queryByText('user@example.com')).not.toBeInTheDocument();
});

test.each([
  ['ended', { visitor: 'ADMIN', impersonation: undefined }, '/admin/users'],
  ['is another User now', { impersonation: { userEmail: 'b@example.com', secondsLeft: 9 } }, '/'],
] as const)('AC10_aTabNoticesOnFocusThatItChangedInAnotherTab (%s)', async (_, change, page) => {
  renderWithQueryClient(<ImpersonationBanner />);
  await screen.findByText('user@example.com');
  sessionIs(change);

  act(() => {
    window.dispatchEvent(new Event('visibilitychange'));
  });

  await waitFor(() => {
    expect(loadPage).toHaveBeenCalledWith(page);
  });
});
