import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  changeStationNames,
  enterPreviousCallsign,
  getStationLocation,
  type ListedStationResponse,
  resetStationLocation,
  revokeStationToken,
  searchStations,
  searchStationTokens,
  typeStationLocation,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { StationSignInsPage } from './StationSignInsPage';
// Loaded before the tests: the first time, it can take longer than a test waits.
import './LocationMap';
import { StationsPage } from './StationsPage';

vi.mock('../../../api');

const HAM: ListedStationResponse = {
  id: '7',
  callsign: 'N0CALL',
  kind: 'HAM',
  firstName: 'Bob',
  lastName: 'Example',
  licenseFirstName: 'Robin',
  licenseLastName: 'Example',
  status: 'ACTIVE',
  isLocationMissing: true,
  isClaimed: true,
  version: 3,
};
const REPLACED: ListedStationResponse = { ...HAM, id: '5', callsign: 'N0OLD', status: 'REPLACED' };
const TEMPORARY: ListedStationResponse = {
  id: '0b1a',
  callsign: 'EMCOMM',
  kind: 'TEMPORARY',
  status: 'ACTIVE',
  isLocationMissing: true,
  isClaimed: false,
  version: 0,
};

function pageOf<Row>(content: Row[]) {
  return answer({
    content,
    page: { number: 0, size: 20, totalElements: content.length, totalPages: 1 },
  });
}

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN');
  vi.mocked(searchStations).mockResolvedValue(pageOf([HAM, REPLACED, TEMPORARY]));
});

async function openPage() {
  renderWithQueryClient(
    <MemoryRouter>
      <StationsPage />
    </MemoryRouter>,
  );
  await screen.findByRole('cell', { name: 'N0CALL' });
}

async function manage(action: string) {
  await openPage();
  press('Manage N0CALL');
  press(action);
}

function pressIn(dialogName: string, buttonName: RegExp | string) {
  const dialog = within(screen.getByRole('dialog', { name: dialogName }));
  fireEvent.click(dialog.getByRole('button', { name: buttonName }));
}

test('AC14_licensedAndTemporaryStationsAreSearchedAndFilteredByTheServer', async () => {
  await openPage();
  expect(screen.getByRole('cell', { name: 'Temporary' })).toBeInTheDocument();
  expect(screen.getByRole('cell', { name: 'Replaced' })).toBeInTheDocument();

  await fill('Callsign or name', 'bob');
  press(/Search/);
  fireEvent.change(screen.getByLabelText('Kind'), { target: { value: 'HAM' } });
  fireEvent.change(screen.getByLabelText('Status'), { target: { value: 'ACTIVE' } });
  fireEvent.change(screen.getByLabelText('Location'), { target: { value: 'MISSING' } });

  await waitFor(() => {
    expect(searchStations).toHaveBeenLastCalledWith(
      expect.objectContaining({
        body: { text: 'bob', kind: 'HAM', status: 'ACTIVE', isLocationMissing: true },
      }),
    );
  });
});

test('AC14_onlyActiveLicensedStationsCanBeManaged', async () => {
  await openPage();

  expect(screen.getByRole('button', { name: 'Edit names of N0OLD' })).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Manage N0OLD' })).not.toBeInTheDocument();
  expect(screen.queryByRole('button', { name: /EMCOMM/ })).not.toBeInTheDocument();
});

test('AC14_namesAreEditedInTheRowAndTheNameOnTheLicenseIsNotAChangedOne', async () => {
  vi.mocked(changeStationNames).mockResolvedValue(answer(undefined));
  await openPage();
  press('Edit names of N0CALL');

  await fill('First name', 'Rob');
  press('Save');

  await waitFor(() => {
    expect(changeStationNames).toHaveBeenCalledWith({
      path: { id: 7 },
      body: { changedFirstName: 'Rob', changedLastName: undefined, version: 3 },
    });
  });
  await waitFor(() => {
    expect(screen.queryByRole('button', { name: 'Save' })).not.toBeInTheDocument();
  });
});

test('AC14_thePreviousCallsignIsEnteredWithAWarning', async () => {
  vi.mocked(enterPreviousCallsign).mockResolvedValue(answer(undefined));
  await manage('Enter previous callsign');
  expect(screen.getByText(/This can't be undone/)).toBeInTheDocument();

  await fill('Previous callsign', 'n0old');
  pressIn('Enter the previous callsign', /Link the old Station/);

  expect(await screen.findByText('N0CALL has replaced N0OLD.')).toBeInTheDocument();
  expect(enterPreviousCallsign).toHaveBeenCalledWith({
    path: { id: 7 },
    body: { callsign: 'n0old', version: 3 },
  });
});

test('AC15_theLocationIsResetAfterConfirming', async () => {
  vi.mocked(resetStationLocation).mockResolvedValue(answer(undefined));
  await manage('Reset to license address');
  expect(resetStationLocation).not.toHaveBeenCalled();

  pressIn('Reset the location?', 'Reset to license address');

  expect(
    await screen.findByText('The location of N0CALL is the license address again.'),
  ).toBeInTheDocument();
  expect(resetStationLocation).toHaveBeenCalledWith({ path: { id: 7 }, body: { version: 3 } });
});

test('AC16_aLocationIsTyped', async () => {
  vi.mocked(typeStationLocation).mockResolvedValue(answer(undefined));
  await manage('Type a location');
  pressIn('Type a location', /Save location/);
  expect(await screen.findByText('Enter this first.')).toBeInTheDocument();

  await fill('Location', 'EM28');
  pressIn('Type a location', /Save location/);

  expect(await screen.findByText('N0CALL has a new location.')).toBeInTheDocument();
  expect(typeStationLocation).toHaveBeenCalledWith({
    path: { id: 7 },
    body: { location: 'EM28', version: 3 },
  });
});

test('AC16_twoCrossingStreetsAreSentAsTheApiExpectsThem', async () => {
  vi.mocked(typeStationLocation).mockResolvedValue(answer(undefined));
  await manage('Type a location');
  fireEvent.click(screen.getByRole('checkbox', { name: 'Two streets that cross' }));

  await fill('Street', 'Douglas');
  await fill('Crossing street', 'Tudor');
  await fill('City and state', "Lee's Summit, MO");
  pressIn('Type a location', /Save location/);

  await waitFor(() => {
    expect(typeStationLocation).toHaveBeenCalledWith({
      path: { id: 7 },
      body: {
        location: '{"streets":["Douglas","Tudor"],"city":"Lee\'s Summit, MO"}',
        version: 3,
      },
    });
  });
});

test('AC17_theLocationIsShownWithItsDetailsAndAMap', async () => {
  vi.mocked(getStationLocation).mockResolvedValue(
    answer({
      latitude: 38.9142,
      longitude: -94.3781,
      gridSquare: 'EM28TV',
      isLocationTyped: true,
      mapTileUrl: 'https://tiles.example/{z}/{x}/{y}.png',
    }),
  );
  await openPage();
  press('Location of N0CALL');

  expect(await screen.findByText('38.91420, -94.37810')).toBeInTheDocument();
  expect(screen.getByText('EM28TV')).toBeInTheDocument();
  expect(screen.getByText('Typed by an Admin')).toBeInTheDocument();
  expect(screen.queryByText('County')).not.toBeInTheDocument();
  expect(await screen.findByAltText('N0CALL')).toBeInTheDocument();
  expect(screen.getByRole('link', { name: 'OpenStreetMap contributors' })).toBeInTheDocument();
});

test('AC17_withoutALocationTheDialogSaysSo', async () => {
  vi.mocked(getStationLocation).mockResolvedValue(
    answer({ isLocationTyped: false, mapTileUrl: 'https://tiles.example/{z}/{x}/{y}.png' }),
  );
  await openPage();
  press('Location of N0CALL');

  expect(await screen.findByText(/has no location, so there is no map/)).toBeInTheDocument();
  expect(screen.queryByText('Source')).not.toBeInTheDocument();
});

test('AC18_signInsAreSearchedAndRevoked', async () => {
  vi.mocked(revokeStationToken).mockResolvedValue(answer(undefined));
  vi.mocked(searchStationTokens).mockResolvedValue(
    pageOf([
      {
        id: 'a1',
        callsign: 'N0CALL',
        createdAt: '2026-12-29T12:00:00Z',
        lastUsedAt: '2026-12-29T12:00:00Z',
      },
    ]),
  );
  renderWithQueryClient(
    <MemoryRouter>
      <StationSignInsPage />
    </MemoryRouter>,
  );
  await fill('Callsign', 'n0');
  press(/Search/);
  await waitFor(() => {
    expect(searchStationTokens).toHaveBeenLastCalledWith(
      expect.objectContaining({ body: { callsign: 'n0' } }),
    );
  });

  fireEvent.click(await screen.findByRole('button', { name: 'Revoke a sign-in of N0CALL' }));
  pressIn('Revoke this sign-in?', 'Revoke');

  expect(await screen.findByText('A sign-in of N0CALL is revoked.')).toBeInTheDocument();
  expect(revokeStationToken).toHaveBeenCalledWith({ path: { id: 'a1' } });
});
