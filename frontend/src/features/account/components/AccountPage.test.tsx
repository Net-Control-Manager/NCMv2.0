import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, Outlet, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  type AccountResponse,
  changePassword,
  changePhoneNumber,
  deleteAccount,
  enterSecondFactor,
  getAccount,
  getStations,
  logIn,
  requestEmailChange,
  startEmailCodes,
  startUserTotp,
  turnOffEmailCodes,
  turnOffTotp,
  turnOnEmailCodes,
  turnOnTotp,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { adminActsAs, answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { AccountDeletedPage } from './AccountDeletedPage';
import { AccountPage } from './AccountPage';

vi.mock('../../../api');

const EMAIL = 'user@example.com';
const NEW_PASSWORD = 'a long new password';
const ACCOUNT = { email: EMAIL, phoneNumber: null, isDarkMode: null } as unknown as AccountResponse;
const PASSWORD_MISSING = { code: 'RECENT_PASSWORD_REQUIRED', detail: 'Log in again.' };
const CODE_MISSING = { code: 'RECENT_CODE_REQUIRED', detail: 'Enter a code.' };
const OK = answer(undefined);

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('USER');
  vi.mocked(getAccount).mockResolvedValue(answer(ACCOUNT));
  vi.mocked(getStations).mockResolvedValue(answer([]));
  vi.mocked(logIn).mockResolvedValue(OK);
  vi.mocked(enterSecondFactor).mockResolvedValue(OK);
  vi.mocked(changePassword).mockResolvedValue(OK);
  vi.mocked(requestEmailChange).mockResolvedValue(OK);
  vi.mocked(deleteAccount).mockResolvedValue(OK);
  vi.mocked(turnOffTotp).mockResolvedValue(OK);
  vi.mocked(turnOffEmailCodes).mockResolvedValue(OK);
  vi.mocked(startEmailCodes).mockResolvedValue(OK);
  vi.mocked(turnOnEmailCodes).mockResolvedValue(OK);
  vi.mocked(startUserTotp).mockResolvedValue(
    answer({ secret: 'ABCDEFGH', setupUri: 'otpauth://totp/NCM:user?secret=ABCDEFGH' }),
  );
  vi.mocked(turnOnTotp).mockResolvedValue(answer({ codes: ['AAAA-BBBB', 'CCCC-DDDD'] }));
});

async function openPage() {
  const router = createMemoryRouter(
    [
      {
        element: <Outlet />,
        children: [
          { path: '/', element: <p>Home page</p> },
          { path: '/account', element: <AccountPage /> },
          { path: '/account/deleted', element: <AccountDeletedPage /> },
        ],
      },
    ],
    { initialEntries: ['/account'] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  await screen.findByRole('region', { name: 'Email address' });
  return router;
}

function panel(name: string) {
  return within(screen.getByRole('region', { name }));
}

async function typeNewPassword() {
  await fill('New password', NEW_PASSWORD);
  await fill('Repeat the new password', NEW_PASSWORD);
  press(/Change password/);
}

function inDialog(name: string) {
  return within(screen.getByRole('dialog', { name }));
}

test('A27_AC11_anAdminWhoActsAsTheUserSeesOnlyWhatTheyMayChange', async () => {
  adminActsAs('user@example.com');
  renderWithQueryClient(<AccountPage />);

  expect(await screen.findByRole('region', { name: 'Phone number' })).toBeInTheDocument();
  expect(screen.queryByRole('region', { name: 'Email address' })).not.toBeInTheDocument();
  expect(screen.queryByRole('region', { name: 'Password' })).not.toBeInTheDocument();
  expect(screen.queryByRole('button', { name: /Delete/ })).not.toBeInTheDocument();
});

test('AC14_changesThePassword', async () => {
  await openPage();

  await typeNewPassword();

  expect(await screen.findByText('Your password is changed.')).toBeInTheDocument();
  expect(changePassword).toHaveBeenCalledExactlyOnceWith({ body: { newPassword: NEW_PASSWORD } });
  expect(screen.getByLabelText('New password')).toHaveValue('');
  expect(screen.getByLabelText('Repeat the new password')).toHaveValue('');
});

test('AC14_savesThePhoneNumber', async () => {
  const phoneNumber = '+1 402 555 0100';
  vi.mocked(changePhoneNumber).mockResolvedValue(answer({ ...ACCOUNT, phoneNumber }));
  await openPage();

  await fill('Phone number', ` ${phoneNumber} `);
  press(/Save/);

  expect(await screen.findByText('Your phone number is saved.')).toBeInTheDocument();
  expect(changePhoneNumber).toHaveBeenCalledWith({ body: { phoneNumber } });
});

test('A24_AC4_showsTheReasonAtTheFieldIfNcmRefusesThePhoneNumber', async () => {
  const message = 'Enter a valid phone number.';
  vi.mocked(changePhoneNumber).mockRejectedValue({
    code: 'BAD_REQUEST',
    detail: 'Invalid request content.',
    fieldErrors: [{ field: 'phoneNumber', message }],
  });
  await openPage();

  await fill('Phone number', '+1 555 123 4567');
  press(/Save/);

  expect(await screen.findByText(message)).toBeInTheDocument();
  expect(screen.getByRole('textbox', { name: 'Phone number' })).toHaveAccessibleDescription(
    /Enter a valid phone number/,
  );
});

test('A24_AC4_acceptsASavedNumberWithAnExtension', async () => {
  const phoneNumber = '+1 402-555-0100 ext. 12';
  vi.mocked(getAccount).mockResolvedValue(answer({ ...ACCOUNT, phoneNumber }));
  vi.mocked(changePhoneNumber).mockResolvedValue(answer({ ...ACCOUNT, phoneNumber }));
  await openPage();

  press(/Save/);

  expect(await screen.findByText('Your phone number is saved.')).toBeInTheDocument();
  expect(changePhoneNumber).toHaveBeenCalledWith({ body: { phoneNumber } });
});

test('AC14_anEmptyPhoneNumberIsRemoved', async () => {
  vi.mocked(getAccount).mockResolvedValue(answer({ ...ACCOUNT, phoneNumber: '555 1234' }));
  vi.mocked(changePhoneNumber).mockResolvedValue(answer(ACCOUNT));
  await openPage();
  expect(screen.getByRole('textbox', { name: 'Phone number' })).toHaveValue('555 1234');

  await fill('Phone number', '');
  press(/Save/);

  expect(await screen.findByText('Your phone number is removed.')).toBeInTheDocument();
  expect(changePhoneNumber).toHaveBeenCalledWith({ body: { phoneNumber: undefined } });
});

test('AC14_turnsOnAnAppAndShowsTheRecoveryCodesUntilTheyAreSaved', async () => {
  await openPage();
  press('Set up an app');
  expect(await screen.findByText('ABCD EFGH')).toBeInTheDocument();
  visitorIs('USER', 'NONE', ['TOTP', 'RECOVERY_CODE']);

  await fill('Code from your app', '123456');
  press('Turn on');

  expect(await screen.findByText('AAAA-BBBB')).toBeInTheDocument();
  expect(turnOnTotp).toHaveBeenCalledWith({ body: { code: '123456' } });
  press('I saved these codes');
  expect(await screen.findByRole('heading', { name: 'Authenticator app: on' })).toBeInTheDocument();
  expect(screen.queryByText('AAAA-BBBB')).not.toBeInTheDocument();
});

test('AC14_bothMethodsCanBeOnAtOnceAndTheAppCanBeChanged', async () => {
  visitorIs('USER', 'NONE', ['TOTP', 'RECOVERY_CODE']);
  await openPage();
  press('Turn on email codes');
  await fill('Code from your email', '654321');
  visitorIs('USER', 'NONE', ['TOTP', 'RECOVERY_CODE', 'EMAIL']);
  press('Turn on');

  expect(await screen.findByRole('heading', { name: 'Codes by email: on' })).toBeInTheDocument();
  expect(screen.getByRole('heading', { name: 'Authenticator app: on' })).toBeInTheDocument();
  expect(turnOnEmailCodes).toHaveBeenCalledWith({ body: { code: '654321' } });
  press('Change app');
  expect(await screen.findByText(/current app and recovery codes keep working/)).toBeVisible();
});

test.each([
  [
    'Turn off app',
    'Turn off your authenticator app?',
    turnOffTotp,
    'You still need a code by email',
  ],
  [
    'Turn off email codes',
    'Turn off codes by email?',
    turnOffEmailCodes,
    'You still need a code from',
  ],
])('AC14_"%s" asks first and says what remains', async (button, title, turnOff, remains) => {
  visitorIs('USER', 'NONE', ['TOTP', 'RECOVERY_CODE', 'EMAIL']);
  await openPage();
  press(button);
  expect(await screen.findByText(new RegExp(remains))).toBeInTheDocument();
  expect(turnOff).not.toHaveBeenCalled();

  fireEvent.click(inDialog(title).getByRole('button', { name: 'Turn off' }));

  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
  expect(turnOff).toHaveBeenCalledTimes(1);
});

test('AC14_turningOffTheLastMethodSaysThatThePasswordIsEnough', async () => {
  visitorIs('USER', 'NONE', ['EMAIL']);
  await openPage();

  press('Turn off email codes');

  expect(await screen.findByText(/your password alone is enough/)).toBeInTheDocument();
});

test('AC15_asksForALinkAndSaysThatNothingChangesYet', async () => {
  await openPage();

  await fill('New email address', 'new@example.com');
  press(/Send link/);

  const status = panel('Email address').getByRole('status');
  await waitFor(() => {
    expect(status).toHaveTextContent('If new@example.com can be used, a link is on its way');
  });
  expect(status).toHaveTextContent(`We also wrote to ${EMAIL}`);
  expect(requestEmailChange).toHaveBeenCalledWith({ body: { newEmail: 'new@example.com' } });
});

test('AC15_saysWhyALinkCannotBeSent', async () => {
  vi.mocked(requestEmailChange).mockRejectedValue({ code: 'EMAIL_UNCHANGED', detail: 'Same one.' });
  await openPage();

  await fill('New email address', EMAIL);
  press(/Send link/);

  expect(await screen.findByRole('alert')).toHaveTextContent('Same one.');
  expect(panel('Email address').getByRole('status')).toBeEmptyDOMElement();
});

test('AC16_deletingSaysWhatHappensAndEndsOnAPageThatSaysItAgain', async () => {
  const router = await openPage();
  press('Delete account');
  const dialog = await screen.findByRole('dialog', { name: 'Delete your account?' });
  expect(dialog).toHaveTextContent('Your Stations are released');
  expect(dialog).toHaveTextContent('NCM keeps your account');
  expect(dialog).toHaveTextContent('only an Admin can restore');
  expect(dialog).toHaveTextContent(`${EMAIL} can't be used to sign up again`);
  expect(deleteAccount).not.toHaveBeenCalled();
  visitorIs('GUEST');

  press('Delete my account');

  expect(
    await screen.findByRole('heading', { name: 'Your account is deleted' }),
  ).toBeInTheDocument();
  expect(deleteAccount).toHaveBeenCalledTimes(1);
  expect(router.state.location.pathname).toBe('/account/deleted');
});

test('AC16_cancellingDeletesNothing', async () => {
  await openPage();
  press('Delete account');
  await screen.findByRole('dialog');

  press('Cancel');

  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(deleteAccount).not.toHaveBeenCalled();
});

test('AC16_thePageAboutADeletionCannotBeOpenedWithoutOne', async () => {
  const router = await openPage();

  await router.navigate('/account/deleted');

  expect(await screen.findByText('Home page')).toBeInTheDocument();
});

test('AC17_without2faThePasswordIsAskedAndTheChangeFinishesByItself', async () => {
  vi.mocked(changePassword).mockRejectedValueOnce(PASSWORD_MISSING);
  await openPage();
  await typeNewPassword();
  await screen.findByRole('dialog', { name: "Confirm it's you" });

  await fill('Password', 'the old password');
  press(/Continue/);

  expect(await screen.findByText('Your password is changed.')).toBeInTheDocument();
  expect(logIn).toHaveBeenCalledWith({ body: { email: EMAIL, password: 'the old password' } });
  expect(changePassword).toHaveBeenCalledTimes(2);
  expect(changePassword).toHaveBeenLastCalledWith({ body: { newPassword: NEW_PASSWORD } });
});

test('AC17_confirmingWithThePasswordKeepsWhatWasTypedElsewhere', async () => {
  vi.mocked(changePassword).mockRejectedValueOnce(PASSWORD_MISSING);
  await openPage();
  await fill('New email address', 'half-typed');
  await typeNewPassword();
  await fill('Password', 'the old password');
  press(/Continue/);

  await screen.findByText('Your password is changed.');

  expect(screen.getByLabelText('New email address')).toHaveValue('half-typed');
});

test('AC17_with2faACodeIsAsked', async () => {
  visitorIs('USER', 'NONE', ['TOTP', 'RECOVERY_CODE']);
  vi.mocked(requestEmailChange).mockRejectedValueOnce(CODE_MISSING);
  await openPage();
  await fill('New email address', 'new@example.com');
  press(/Send link/);

  await fill('Code from your app', '123456');
  press(/Continue/);

  expect(await screen.findByText(/a link is on its way/)).toBeInTheDocument();
  expect(requestEmailChange).toHaveBeenCalledTimes(2);
  expect(logIn).not.toHaveBeenCalled();
});

test('AC17_aWrongPasswordKeepsAskingAndChangesNothing', async () => {
  vi.mocked(deleteAccount).mockRejectedValue(PASSWORD_MISSING);
  vi.mocked(logIn).mockRejectedValue({ code: 'PASSWORD_WRONG', detail: 'Not right.' });
  await openPage();
  press('Delete account');
  press('Delete my account');

  await fill('Password', 'a wrong password');
  press(/Continue/);

  expect(await screen.findByRole('alert')).toHaveTextContent('Not right.');
  expect(deleteAccount).toHaveBeenCalledTimes(1);
});

test('AC17_closingTheQuestionTurnsNothingOff', async () => {
  visitorIs('USER', 'NONE', ['EMAIL']);
  vi.mocked(turnOffEmailCodes).mockRejectedValue(CODE_MISSING);
  await openPage();
  press('Turn off email codes');
  press('Turn off');
  await screen.findByRole('dialog', { name: "Confirm it's you" });

  fireEvent.click(inDialog("Confirm it's you").getByRole('button', { name: 'Close' }));

  await waitFor(() => {
    expect(
      inDialog('Turn off codes by email?').getByRole('button', { name: 'Cancel' }),
    ).toBeEnabled();
  });
  expect(turnOffEmailCodes).toHaveBeenCalledTimes(1);
  expect(screen.getByText('Codes by email: on')).toBeInTheDocument();
});

test('AC17_settingUpAnAppAsksBeforeItShowsTheQrCode', async () => {
  vi.mocked(startUserTotp).mockRejectedValueOnce(PASSWORD_MISSING);
  await openPage();
  press('Set up an app');

  await fill('Password', 'the old password');
  press(/Continue/);

  expect(await screen.findByText('ABCD EFGH')).toBeInTheDocument();
  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
});

test('says so when the account cannot be loaded, and can try again', async () => {
  vi.mocked(getAccount).mockRejectedValueOnce(new Error('offline'));
  const router = createMemoryRouter([{ path: '/', element: <AccountPage /> }]);
  renderWithQueryClient(<RouterProvider router={router} />);
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');

  press('Try again');

  expect(await screen.findByRole('region', { name: 'Password' })).toBeInTheDocument();
});

test('after turning on email codes, the focus is on the button that turns them off', async () => {
  await openPage();
  screen.getByRole('button', { name: 'Turn on email codes' }).focus();
  press('Turn on email codes');
  await fill('Code from your email', '654321');
  visitorIs('USER', 'NONE', ['EMAIL']);

  press('Turn on');

  await waitFor(() => {
    expect(screen.getByRole('button', { name: 'Turn off email codes' })).toHaveFocus();
  });
});
