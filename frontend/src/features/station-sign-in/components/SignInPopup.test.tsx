import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { getSession, signInStation, signInTemporaryStation } from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { SignInPopup } from './SignInPopup';

vi.mock('../../../api');

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('GUEST');
  vi.mocked(signInStation).mockResolvedValue(answer(undefined));
  vi.mocked(signInTemporaryStation).mockResolvedValue(answer(undefined));
});

function open(path: string) {
  const router = createMemoryRouter([{ path: '*', element: <SignInPopup /> }], {
    initialEntries: [path],
  });
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

const findPopup = () => screen.findByRole('dialog', { name: 'Welcome to NCM!' });

function expectNoPopup() {
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
}

test('AC13_aGuestSeesThePopupWithItsFourChoicesOnTheHomePage', async () => {
  open('/');

  const popup = within(await findPopup());

  expect(popup.getAllByRole('heading', { level: 3 }).map((heading) => heading.textContent)).toEqual(
    [
      'Enter Your Callsign',
      'Sign Into NCM',
      'Use NCM as a Non-Ham Station',
      'Browse NCM as a Guest',
    ],
  );
});

test('AC13_browsingClosesThePopupForThisVisitAndTheHeaderButtonOpensItAgain', async () => {
  const router = open('/');
  await findPopup();

  press(/Browse NCM/);
  expectNoPopup();
  await router.navigate('/elsewhere');
  await router.navigate('/');
  expectNoPopup();

  press('Sign in');
  expect(await findPopup()).toBeInTheDocument();
});

test('AC13_onOtherPagesOnlyTheHeaderButtonOpensThePopup', async () => {
  open('/elsewhere');
  const button = await screen.findByRole('button', { name: 'Sign in' });
  expectNoPopup();

  fireEvent.click(button);

  expect(await findPopup()).toBeInTheDocument();
});

test('AC13_loggingInLeadsToTheLoginPageAndThePopupIsBackOnTheHomePage', async () => {
  const router = open('/');
  await findPopup();

  fireEvent.click(screen.getByRole('link', { name: /Log In/ }));

  await waitFor(() => {
    expect(router.state.location.pathname).toBe('/login');
  });
  expectNoPopup();
  await router.navigate('/');
  expect(await findPopup()).toBeInTheDocument();
});

test('AC14_anFccCallsignSignsInAndEndsThePopup', async () => {
  open('/');
  await fill('Your callsign', ' w1tst ');
  visitorIs('STATION', 'NONE', [], false, 'W1TST');

  press(/Submit/);

  await waitFor(expectNoPopup);
  expect(signInStation).toHaveBeenCalledWith({ body: { callsign: 'w1tst' } });
  expect(screen.queryByRole('button', { name: 'Sign in' })).not.toBeInTheDocument();
});

test('AC14_aRefusalIsShownAndThePopupStays', async () => {
  vi.mocked(signInStation).mockRejectedValue({
    code: 'STATION_CLAIMED',
    detail: 'This callsign belongs to an account. Log in to use it.',
  });
  open('/');
  await fill('Your callsign', 'W1TST');

  press(/Submit/);

  expect(await screen.findByRole('alert')).toHaveTextContent('Log in to use it.');
  expect(await findPopup()).toBeInTheDocument();
});

test('AC18_aNonHamCallsignSignsInAsATemporaryStation', async () => {
  open('/');
  await fill('Non-ham callsign', 'EMCOMM');
  visitorIs('STATION', 'NONE', [], false, 'EMCOMM');

  press(/Use this callsign/);

  await waitFor(expectNoPopup);
  expect(signInTemporaryStation).toHaveBeenCalledWith({ body: { callsign: 'EMCOMM' } });
  expect(signInStation).not.toHaveBeenCalled();
});

test('AC18_theInfoButtonExplainsWhichCallsignsAreAllowed', async () => {
  open('/');
  await findPopup();
  const explanation = screen.getByText(/3 to 20 letters, digits and hyphens/);
  expect(explanation).not.toBeVisible();

  press('About non-ham callsigns');

  expect(explanation).toBeVisible();
  expect(explanation).toHaveTextContent('at least one letter or digit');
});

test('an empty callsign is not sent', async () => {
  open('/');
  await findPopup();

  press(/Submit/);

  expect(await screen.findByText('Enter a callsign.')).toBeInTheDocument();
  expect(signInStation).not.toHaveBeenCalled();
});

test.each(['USER', 'ADMIN', 'STATION'] as const)('AC13_%s sees no popup', async (visitor) => {
  visitorIs(visitor);
  open('/');

  await waitFor(() => {
    expect(getSession).toHaveResolved();
  });
  // The answer reaches the page.
  await act(async () => {});
  expectNoPopup();
  expect(screen.queryByRole('button')).not.toBeInTheDocument();
});
