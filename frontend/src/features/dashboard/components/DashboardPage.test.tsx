import { act, fireEvent, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { type DashboardResponse, getDashboard, startLicenseImport } from '../../../api';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { DashboardPage } from './DashboardPage';

vi.mock('../../../api');

const DASHBOARD: DashboardResponse = {
  users: 1200,
  newUsers: 3,
  activeStations: 40,
  newActiveStations: 5,
  stationsWithoutLocation: 2,
  stationSignIns: 7,
  newStationSignIns: 6,
  emailsSent: 90,
  emailsFailed: 0,
  openErrors: 4,
  missingKeys: ['TOMTOM_API_KEY'],
  amateurFileDate: '2026-12-27T12:00:00Z',
};

beforeEach(() => {
  vi.resetAllMocks();
  vi.useFakeTimers({ shouldAdvanceTime: true, now: new Date('2026-12-29T13:00:00Z') });
  visitorIs('ADMIN');
  vi.mocked(getDashboard).mockResolvedValue(answer(DASHBOARD));
});

afterEach(() => {
  vi.useRealTimers();
});

async function openPage() {
  renderWithQueryClient(
    <MemoryRouter>
      <DashboardPage />
    </MemoryRouter>,
  );
  await screen.findByRole('region', { name: 'Needs attention' });
}

test.each([
  ['Open errors', '4', 'Not marked as solved', '/admin/logs/error'],
  ['Failed emails', '0', 'In the last 7 days', '/admin/logs/email'],
  ['Missing service keys', '1', 'TomTom API key', '/admin/config/keys'],
  ['Stations without a location', '2', 'Only active ones', '/admin/stations'],
  ['Users', '1,200', '3 new in the last 7 days', '/admin/users'],
  ['Active Stations', '40', '5 new in the last 7 days', '/admin/stations'],
  ['Callsign sign-ins', '7', '6 new in the last 7 days', '/admin/stations/sign-ins'],
  ['Sent emails', '90', 'In the last 7 days', '/admin/logs/email'],
])('AC19_"%s" is shown and leads to its page', async (label, value, note, path) => {
  await openPage();

  const link = screen.getByRole('link', { name: label });
  const card = screen.getAllByRole('listitem').find((item) => item.contains(link));

  expect(link).toHaveAttribute('href', path);
  expect(card).toHaveTextContent(`${label}${value}${note}`);
});

test('AC19_theAgeOfTheFccDataIsShownAndAnImportStarted', async () => {
  vi.mocked(startLicenseImport).mockResolvedValue(answer(undefined));
  await openPage();
  const panel = within(screen.getByRole('region', { name: 'FCC licenses' }));
  expect(panel.getByText(/2 days old/)).toBeInTheDocument();
  expect(panel.getByText('GMRS: not imported yet')).toBeInTheDocument();

  fireEvent.click(panel.getByRole('button', { name: 'Import now' }));

  expect(await panel.findByText(/The import has started/)).toBeInTheDocument();
});

test('AC19_aRefusedImportSaysWhyAndCanBeTriedAgain', async () => {
  const detail = 'An import of licenses is already running.';
  vi.mocked(startLicenseImport).mockRejectedValue({ code: 'IMPORT_RUNNING', detail });
  await openPage();
  const panel = within(screen.getByRole('region', { name: 'FCC licenses' }));

  fireEvent.click(panel.getByRole('button', { name: 'Import now' }));

  expect(await panel.findByRole('alert')).toHaveTextContent(detail);
  expect(panel.queryByText(/The import has started/)).not.toBeInTheDocument();
  expect(panel.getByRole('button', { name: 'Import now' })).toBeEnabled();
});

test('AC19_itIsLoadedAgainWhenThePageGetsTheFocusAndNeverRegularly', async () => {
  await openPage();
  await act(() => vi.advanceTimersByTimeAsync(10 * 60 * 1000));
  expect(getDashboard).toHaveBeenCalledTimes(1);

  await act(async () => {
    window.dispatchEvent(new Event('visibilitychange'));
    await vi.advanceTimersByTimeAsync(10);
  });

  expect(getDashboard).toHaveBeenCalledTimes(2);
});
