import { act, fireEvent, screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { completeSetup, enterSecondFactor, logInAdmin, startTotp } from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { AdminLoginPage } from './AdminLoginPage';

vi.mock('../../../api');

const RECOVERY_CODES = ['AAAA-BBBB-CCCC-DDDD', 'EEEE-FFFF-GGGG-HHHH'];

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(logInAdmin).mockResolvedValue(answer(undefined));
  vi.mocked(enterSecondFactor).mockResolvedValue(answer(undefined));
  setupIsFor({ needsNewPassword: true });
  vi.mocked(completeSetup).mockResolvedValue(answer({ codes: RECOVERY_CODES }));
});

function setupIsFor({ needsNewPassword }: { needsNewPassword: boolean }) {
  vi.mocked(startTotp).mockResolvedValue(
    answer({
      secret: 'ABCDEFGH',
      setupUri: 'otpauth://totp/NCM:admin?secret=ABCDEFGH',
      needsNewPassword,
    }),
  );
}

function openLoginPage() {
  const router = createMemoryRouter(
    [
      { path: '/', element: <p>Home page</p> },
      { path: '/admin/external-service-keys', element: <p>Keys page</p> },
      { path: '/admin/login', element: <AdminLoginPage /> },
    ],
    { initialEntries: ['/', '/admin/login'] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

async function fillSetup(repeatedPassword = 'a long new password') {
  await fill('New password', 'a long new password');
  await fill('Repeat the new password', repeatedPassword);
  await fill('First name', 'Ada');
  await fill('Last name', 'Lovelace');
  await fill('Code from your app', '123 456');
  press(/Finish setup/);
}

async function completeTheSetup() {
  visitorIs('ADMIN', 'ADMIN_SETUP');
  const router = openLoginPage();
  await fillSetup();
  await screen.findByText('AAAA-BBBB-CCCC-DDDD');
  return router;
}

test.each(['GUEST', 'USER'] as const)(
  'AC4_a %s logs in with a password and then owes a code',
  async (visitor) => {
    visitorIs(visitor, 'NONE');
    openLoginPage();
    await fill('Email address', 'admin@example.com');
    await fill('Password', 'secret password');
    visitorIs('ADMIN', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE']);

    press(/Log in/);

    expect(await screen.findByLabelText('Code from your app')).toHaveFocus();
    expect(logInAdmin).toHaveBeenCalledWith({
      body: { email: 'admin@example.com', password: 'secret password' },
    });
  },
);

test.each(['PASSWORD_WRONG', 'LOGIN_PAUSED'])('AC4_shows why a login got %s', async (code) => {
  visitorIs('GUEST', 'NONE');
  vi.mocked(logInAdmin).mockRejectedValue({ code, detail: 'The reason.' });
  openLoginPage();
  await fill('Email address', 'admin@example.com');
  await fill('Password', 'wrong');

  press(/Log in/);

  expect(await screen.findByRole('alert')).toHaveTextContent('The reason.');
});

test('AC4_logsInWithACodeFromTheApp', async () => {
  visitorIs('ADMIN', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE']);
  openLoginPage();
  await fill('Code from your app', '123456');
  visitorIs('ADMIN', 'NONE');

  press(/Continue/);

  expect(await screen.findByText('Keys page')).toBeInTheDocument();
  expect(enterSecondFactor).toHaveBeenCalledWith({ body: { method: 'TOTP', code: '123456' } });
});

test('AC4_logsInWithARecoveryCode', async () => {
  visitorIs('ADMIN', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE']);
  openLoginPage();
  await screen.findByLabelText('Code from your app');
  press('Use a recovery code');
  await fill('Recovery code', 'AAAA-BBBB-CCCC-DDDD');
  visitorIs('ADMIN', 'NONE');

  press(/Continue/);

  expect(await screen.findByText('Keys page')).toBeInTheDocument();
  expect(enterSecondFactor).toHaveBeenCalledWith({
    body: { method: 'RECOVERY_CODE', code: 'AAAA-BBBB-CCCC-DDDD' },
  });
});

test('AC2_theSetupShowsTheSecretAsQrCodeAndText', async () => {
  visitorIs('ADMIN', 'ADMIN_SETUP');
  openLoginPage();

  expect(await screen.findByTitle('QR code for your authenticator app')).toBeInTheDocument();
  expect(screen.getByText('ABCD EFGH')).toBeInTheDocument();
  expect(startTotp).toHaveBeenCalledTimes(1);
});

test('AC2_theSetupCanAskForTheQrCodeAgain', async () => {
  visitorIs('ADMIN', 'ADMIN_SETUP');
  vi.mocked(startTotp).mockRejectedValueOnce(new Error('offline'));
  openLoginPage();
  expect(await screen.findByRole('alert')).toHaveTextContent('The setup could not be loaded.');

  press('Try again');

  expect(await screen.findByText('ABCD EFGH')).toBeInTheDocument();
});

test('AC2_theSetupSendsPasswordNameAndCodeTogether', async () => {
  await completeTheSetup();

  expect(completeSetup).toHaveBeenCalledWith({
    body: {
      newPassword: 'a long new password',
      firstName: 'Ada',
      lastName: 'Lovelace',
      code: '123 456',
    },
  });
});

test('AC6_anInvitedAdminIsNotAskedForAPasswordAgain', async () => {
  visitorIs('ADMIN', 'ADMIN_SETUP');
  setupIsFor({ needsNewPassword: false });
  openLoginPage();
  await fill('First name', 'Ada');
  await fill('Last name', 'Lovelace');
  await fill('Code from your app', '123456');
  expect(screen.queryByLabelText('New password')).not.toBeInTheDocument();

  press(/Finish setup/);

  expect(await screen.findByText('AAAA-BBBB-CCCC-DDDD')).toBeInTheDocument();
  expect(completeSetup).toHaveBeenCalledWith({
    body: { firstName: 'Ada', lastName: 'Lovelace', code: '123456' },
  });
});

test('AC2_theSetupRefusesTwoDifferentPasswords', async () => {
  visitorIs('ADMIN', 'ADMIN_SETUP');
  openLoginPage();

  await fillSetup('another password');

  await waitFor(() => {
    expect(screen.getByLabelText('Repeat the new password')).toHaveAccessibleDescription(
      'The two passwords are different.',
    );
  });
  expect(completeSetup).not.toHaveBeenCalled();
});

test('AC2_theRecoveryCodesCannotBeLeftByAccident', async () => {
  const router = await completeTheSetup();

  await act(() => router.navigate(-1));

  expect(screen.getByRole('dialog', { name: 'Save your codes first' })).toBeInTheDocument();
  press('Back to the codes');
  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
  expect(screen.getByText('AAAA-BBBB-CCCC-DDDD')).toBeInTheDocument();
});

test('AC2_theBrowserAsksBeforeItClosesTheRecoveryCodes', async () => {
  await completeTheSetup();

  // dispatchEvent returns false if a listener prevented the event.
  expect(fireEvent(window, new Event('beforeunload', { cancelable: true }))).toBe(false);
});

test('AC2_theAdminContinuesAfterSayingTheCodesAreSaved', async () => {
  await completeTheSetup();
  visitorIs('ADMIN', 'NONE');

  press('I saved these codes');

  expect(await screen.findByText('Keys page')).toBeInTheDocument();
});
