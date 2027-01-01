import { screen, waitFor } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import { getSession, signOutStation } from '../api';
import { press } from '../testing/form';
import { answer, visitorIs } from '../testing/mockedApi';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { StationSignOut } from './StationSignOut';

vi.mock('../api');

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('STATION', 'NONE', [], false, 'W1TST');
  vi.mocked(signOutStation).mockResolvedValue(answer(undefined));
});

test('AC17_aSignedInStationSeesItsCallsignAndCanSignOut', async () => {
  renderWithQueryClient(<StationSignOut />);
  expect(await screen.findByText('W1TST')).toBeInTheDocument();
  visitorIs('GUEST');

  press('Sign out');

  await waitFor(() => {
    expect(screen.queryByText('W1TST')).not.toBeInTheDocument();
  });
  expect(signOutStation).toHaveBeenCalledTimes(1);
});

test('AC17_saysSoWhenSigningOutFails', async () => {
  vi.mocked(signOutStation).mockRejectedValue(new Error('offline'));
  renderWithQueryClient(<StationSignOut />);
  await screen.findByText('W1TST');

  press('Sign out');

  expect(await screen.findByRole('alert')).toHaveTextContent('You are still signed in. Try again.');
  expect(screen.getByText('W1TST')).toBeInTheDocument();
});

test.each(['GUEST', 'USER', 'ADMIN'] as const)('AC17_%s is not offered it', async (visitor) => {
  visitorIs(visitor);
  renderWithQueryClient(<StationSignOut />);

  await waitFor(() => {
    expect(getSession).toHaveBeenCalled();
  });
  expect(screen.queryByRole('button')).not.toBeInTheDocument();
});
