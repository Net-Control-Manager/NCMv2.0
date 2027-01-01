import { screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  chooseStation,
  claimStation,
  type ClaimedStationResponse,
  getStations,
  releaseStation,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { StationsPanel } from './StationsPanel';

vi.mock('../../../api');

const HAM: ClaimedStationResponse = {
  id: 5,
  callsign: 'W1TST',
  kind: 'HAM',
  isDeactivated: false,
};
const GMRS: ClaimedStationResponse = {
  id: 6,
  callsign: 'WRAA001',
  kind: 'GMRS',
  isDeactivated: false,
};

beforeEach(() => {
  vi.resetAllMocks();
  userHas([]);
  vi.mocked(claimStation).mockResolvedValue(answer(HAM));
  vi.mocked(chooseStation).mockResolvedValue(answer(undefined));
  vi.mocked(releaseStation).mockResolvedValue(answer(undefined));
});

/** What the API answers from now on. */
function userHas(stations: ClaimedStationResponse[], currentCallsign?: string) {
  vi.mocked(getStations).mockResolvedValue(answer(stations));
  visitorIs('USER', 'NONE', [], false, currentCallsign);
}

function open() {
  renderWithQueryClient(
    <MemoryRouter>
      <StationsPanel />
    </MemoryRouter>,
  );
}

async function askToClaim() {
  await fill('Your FCC callsign', 'w1tst');
  press(/Continue/);
  await screen.findByRole('dialog', { name: 'Is W1TST your callsign?' });
}

test('AC1_theCallsignIsAskedFirstAndThenTheAddressOnTheLicense', async () => {
  open();
  await askToClaim();
  expect(screen.getByRole('dialog')).toHaveTextContent('exactly as it appears on your FCC license');
  expect(claimStation).not.toHaveBeenCalled();
  userHas([HAM], 'W1TST');

  await fill('Address on your FCC license', '220 SE Green St');
  press(/Connect Station/);

  expect(await screen.findByText('W1TST is connected to your account.')).toBeInTheDocument();
  expect(await screen.findByText('You act as this Station.')).toBeInTheDocument();
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(claimStation).toHaveBeenCalledWith({
    body: { callsign: 'W1TST', address: '220 SE Green St' },
  });
});

test('AC2_thePoBoxIsAskedForIfTheLicenseHasOnlyThat', async () => {
  open();
  await askToClaim();

  expect(screen.getByRole('dialog')).toHaveTextContent('only a PO box, enter the PO box');
});

test('AC3_aRefusalIsShownInTheDialogWhichStaysOpen', async () => {
  const detail = 'We were unable to verify this callsign. Please try again.';
  vi.mocked(claimStation).mockRejectedValue({ code: 'CLAIM_NOT_VERIFIED', detail });
  open();
  await askToClaim();

  await fill('Address on your FCC license', '1 Wrong St');
  press(/Connect Station/);

  expect(await screen.findByRole('alert')).toHaveTextContent(detail);
  expect(screen.getByRole('dialog')).toBeInTheDocument();
});

test('AC7_aStationIsReleasedOnlyAfterConfirming', async () => {
  userHas([HAM], 'W1TST');
  open();
  await screen.findByRole('heading', { name: 'Ham Station: W1TST' });

  press('Release W1TST');
  expect(await screen.findByRole('dialog', { name: 'Release W1TST?' })).toHaveTextContent('erased');
  expect(releaseStation).not.toHaveBeenCalled();
  userHas([]);
  press('Release Station');

  await waitFor(() => {
    expect(screen.queryByText('Ham Station: W1TST')).not.toBeInTheDocument();
  });
  expect(releaseStation).toHaveBeenCalledWith({ path: { id: 5 } });
});

test('AC8_aDeactivatedStationIsShownAsSuchAndCannotBeChosen', async () => {
  userHas([{ ...HAM, isDeactivated: true }, GMRS], 'WRAA001');
  open();

  expect(await screen.findByText(/This Station is deactivated/)).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: /Act as/ })).not.toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Release W1TST' })).toBeInTheDocument();
});

test('AC10_aUserSwitchesToTheirOtherStation', async () => {
  userHas([HAM, GMRS], 'W1TST');
  open();
  await screen.findByRole('button', { name: 'Act as WRAA001' });
  expect(screen.queryByRole('button', { name: 'Act as W1TST' })).not.toBeInTheDocument();
  userHas([HAM, GMRS], 'WRAA001');

  press('Act as WRAA001');

  expect(await screen.findByRole('button', { name: 'Act as W1TST' })).toBeInTheDocument();
  expect(chooseStation).toHaveBeenCalledWith({ body: { stationId: 6 } });
});

test('says so when the Stations cannot be loaded', async () => {
  vi.mocked(getStations).mockRejectedValue(new Error('offline'));
  open();

  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');
});

test('A31_AC7_theDialogSaysToTypeOnlyTheStreetLineAsOnTheLicense', async () => {
  open();
  await askToClaim();

  const dialog = screen.getByRole('dialog');
  expect(dialog).toHaveTextContent('only the street line of your address, exactly as it appears');
  expect(
    screen.getByRole('textbox', { name: 'Address on your FCC license' }),
  ).toHaveAccessibleDescription(
    /Leave out the city, state and ZIP code. Example: 123 N Main St. If the license says St, type St, not Street/,
  );
});

test('A31_AC7_theDialogSaysTheSameForEveryCallsign', async () => {
  open();
  await askToClaim();
  const text = screen.getByRole('dialog').textContent;
  press('Close');
  await fill('Your FCC callsign', 'W1XYZ');
  press(/Continue/);

  const other = await screen.findByRole('dialog', { name: 'Is W1XYZ your callsign?' });
  expect(other.textContent).toBe(text.replace('W1TST', 'W1XYZ'));
});
