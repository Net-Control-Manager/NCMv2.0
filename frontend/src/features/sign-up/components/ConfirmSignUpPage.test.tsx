import { act, fireEvent, screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  completeSignUp,
  getAccount,
  logIn,
  startEmailCodes,
  startUserTotp,
  turnOnEmailCodes,
  turnOnTotp,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { ConfirmSignUpPage } from './ConfirmSignUpPage';

vi.mock('../../../api');

const NEW_PASSWORD = 'a long new password';
const RECOVERY_CODES = ['AAAA-BBBB-CCCC-DDDD', 'EEEE-FFFF-GGGG-HHHH'];

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('GUEST');
  vi.mocked(completeSignUp).mockResolvedValue(answer(undefined));
  vi.mocked(startUserTotp).mockResolvedValue(
    answer({ secret: 'ABCDEFGH', setupUri: 'otpauth://totp/NCM:user?secret=ABCDEFGH' }),
  );
  vi.mocked(turnOnTotp).mockResolvedValue(answer({ codes: RECOVERY_CODES }));
  vi.mocked(startEmailCodes).mockResolvedValue(answer(undefined));
  vi.mocked(turnOnEmailCodes).mockResolvedValue(answer(undefined));
});

function openLink(hash = '#the-token') {
  const router = createMemoryRouter(
    [
      { path: '/', element: <p>Home page</p> },
      { path: '/signup/confirm', element: <ConfirmSignUpPage /> },
    ],
    { initialEntries: [`/signup/confirm${hash}`] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

async function choosePassword(phoneNumber = '', repeatedPassword = NEW_PASSWORD) {
  await fill('New password', NEW_PASSWORD);
  await fill('Repeat the new password', repeatedPassword);
  await fill('Phone number (optional)', phoneNumber);
  press(/Create account/);
}

async function signUp() {
  const router = openLink();
  await choosePassword();
  await screen.findByRole('dialog', { name: 'Protect your account' });
  return router;
}

test('AC9_openingTheLinkRemovesItsTokenAndUsesNothingUp', async () => {
  const router = openLink();

  await waitFor(() => {
    expect(router.state.location.hash).toBe('');
  });
  expect(router.state.historyAction).toBe('REPLACE');
  expect(screen.getByLabelText('New password')).toBeInTheDocument();
  expect(completeSignUp).not.toHaveBeenCalled();
});

test('AC9_aSecondLinkOpenedInTheSameTabReplacesTheFirst', async () => {
  const router = openLink();
  await screen.findByLabelText('New password');

  await act(() => router.navigate('#another-token'));
  await choosePassword();

  await screen.findByRole('dialog');
  expect(completeSignUp).toHaveBeenCalledWith({
    body: { token: 'another-token', password: NEW_PASSWORD, phoneNumber: undefined },
  });
});

test('AC9_sendsTheTokenThePasswordAndThePhoneNumber', async () => {
  openLink();

  await choosePassword(' +1 402 555 0100 ');

  await screen.findByRole('dialog');
  expect(completeSignUp).toHaveBeenCalledWith({
    body: { token: 'the-token', password: NEW_PASSWORD, phoneNumber: '+1 402 555 0100' },
  });
});

test('AC9_refusesTwoDifferentPasswordsAndAWrongPhoneNumber', async () => {
  openLink();

  await choosePassword('call me', NEW_PASSWORD);
  expect(await screen.findByText(/Enter a phone number/)).toBeInTheDocument();
  await choosePassword('', 'another password');

  expect(await screen.findByText('The two passwords are different.')).toBeInTheDocument();
  expect(completeSignUp).not.toHaveBeenCalled();
});

test('AC9_aRefusedPasswordKeepsTheForm', async () => {
  vi.mocked(completeSignUp).mockRejectedValueOnce({
    code: 'PASSWORD_LEAKED',
    detail: 'This password was leaked.',
  });
  openLink();
  await choosePassword();
  expect(await screen.findByRole('alert')).toHaveTextContent('This password was leaked.');

  await choosePassword();

  expect(await screen.findByRole('dialog')).toBeInTheDocument();
});

test.each([
  ['a link that was refused', '#the-token'],
  ['an address without a token', ''],
])('AC9_%s leads to a new one', async (_, hash) => {
  vi.mocked(completeSignUp).mockRejectedValue({ code: 'LINK_INVALID', detail: 'No.' });
  openLink(hash);
  if (hash) await choosePassword();

  expect(await screen.findByRole('link', { name: 'Get a new link' })).toHaveAttribute(
    'href',
    '/signup',
  );
  expect(screen.queryByLabelText('New password')).not.toBeInTheDocument();
});

test('AC9_anAddressThatIsInUseLeadsToTheLogin', async () => {
  vi.mocked(completeSignUp).mockRejectedValue({ code: 'EMAIL_IN_USE', detail: 'No.' });
  openLink();

  await choosePassword();

  expect(await screen.findByRole('link', { name: 'Log in' })).toHaveAttribute('href', '/login');
  expect(screen.getByRole('link', { name: 'Forgot your password?' })).toBeInTheDocument();
});

test('AC10_aReloadAfterSigningUpLeadsToTheHomePage', async () => {
  visitorIs('USER');

  openLink('');

  expect(await screen.findByText('Home page')).toBeInTheDocument();
});

test.each(['Not now', 'Close'])(
  'AC10_"%s" declines 2FA and leads to the home page',
  async (name) => {
    await signUp();

    press(name);

    expect(await screen.findByText('Home page')).toBeInTheDocument();
    expect(startUserTotp).not.toHaveBeenCalled();
    expect(startEmailCodes).not.toHaveBeenCalled();
  },
);

test('AC10_withAnAppTheRecoveryCodesMustBeSavedFirst', async () => {
  await signUp();
  press('Use an authenticator app');
  expect(await screen.findByText('ABCD EFGH')).toBeInTheDocument();
  await fill('Code from your app', '123456');
  press(/Turn on/);

  expect(await screen.findByText('AAAA-BBBB-CCCC-DDDD')).toBeInTheDocument();
  expect(screen.queryByText('Home page')).not.toBeInTheDocument();
  press('I saved these codes');

  expect(await screen.findByText('Home page')).toBeInTheDocument();
  expect(turnOnTotp).toHaveBeenCalledWith({ body: { code: '123456' } });
});

test('AC10_thePopupCannotBeClosedWhileTheRecoveryCodesAreOnTheirWay', async () => {
  const codes = answer({ codes: RECOVERY_CODES });
  let sendCodes: () => void = () => undefined;
  vi.mocked(turnOnTotp).mockReturnValue(
    new Promise<typeof codes>((resolve) => {
      sendCodes = () => {
        resolve(codes);
      };
    }),
  );
  await signUp();
  press('Use an authenticator app');
  await fill('Code from your app', '123456');
  press(/Turn on/);
  await waitFor(() => {
    expect(turnOnTotp).toHaveBeenCalled();
  });

  fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' });
  sendCodes();

  expect(await screen.findByText('AAAA-BBBB-CCCC-DDDD')).toBeInTheDocument();
});

test('AC17_aPopupThatWasOpenForLongAsksForThePasswordFirst', async () => {
  vi.mocked(startUserTotp).mockRejectedValueOnce({ code: 'RECENT_PASSWORD_REQUIRED' });
  vi.mocked(getAccount).mockResolvedValue(answer({ email: 'user@example.com' }));
  vi.mocked(logIn).mockResolvedValue(answer(undefined));
  visitorIs('USER');
  await signUp();
  press('Use an authenticator app');

  await fill('Password', NEW_PASSWORD);
  press(/Continue/);

  expect(await screen.findByText('ABCD EFGH')).toBeInTheDocument();
});

test('AC10_emailCodesAreTurnedOnWithACodeFromTheEmail', async () => {
  await signUp();
  press('Get codes by email');
  await fill('Code from your email', '654321');

  press(/Turn on/);

  expect(await screen.findByText('Home page')).toBeInTheDocument();
  expect(startEmailCodes).toHaveBeenCalledTimes(1);
  expect(turnOnEmailCodes).toHaveBeenCalledWith({ body: { code: '654321' } });
});

test('AC10_aWrongCodeKeepsThePopupOpen', async () => {
  vi.mocked(turnOnEmailCodes).mockRejectedValue({ code: 'CODE_WRONG', detail: 'Wrong code.' });
  await signUp();
  press('Get codes by email');
  await fill('Code from your email', '654321');

  press(/Turn on/);

  expect(await screen.findByRole('alert')).toHaveTextContent('Wrong code.');
  press('Back');
  expect(screen.getByRole('button', { name: 'Not now' })).toBeInTheDocument();
});

test('AC20_anEmailCodeThatCannotBeSentCanBeAskedForAgain', async () => {
  vi.mocked(startEmailCodes).mockRejectedValueOnce({
    code: 'EMAIL_NOT_SENT',
    detail: 'The email could not be sent.',
  });
  await signUp();
  press('Get codes by email');
  expect(await screen.findByRole('alert')).toHaveTextContent('The email could not be sent.');

  press('Get codes by email');

  expect(await screen.findByLabelText('Code from your email')).toBeInTheDocument();
});
