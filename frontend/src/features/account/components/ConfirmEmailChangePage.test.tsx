import { screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { confirmEmailChange, enterSecondFactor, getAccount, logIn, logOut } from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { ConfirmEmailChangePage } from './ConfirmEmailChangePage';

vi.mock('../../../api');

const OLD_EMAIL = 'old@example.com';

beforeEach(() => {
  vi.resetAllMocks();
  localStorage.clear();
  sessionStorage.clear();
  visitorIs('USER');
  accountIs(OLD_EMAIL);
  vi.mocked(confirmEmailChange).mockResolvedValue(answer(undefined));
  vi.mocked(logIn).mockResolvedValue(answer(undefined));
  vi.mocked(logOut).mockResolvedValue(answer(undefined));
  vi.mocked(enterSecondFactor).mockResolvedValue(answer(undefined));
});

function accountIs(email: string) {
  vi.mocked(getAccount).mockResolvedValue(answer({ email }));
}

function openLink(hash = '#the-token') {
  const router = createMemoryRouter(
    [{ path: '/account/confirm-email', element: <ConfirmEmailChangePage /> }],
    { initialEntries: [`/account/confirm-email${hash}`] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

async function logInAs(email: string) {
  await fill('Email address', email);
  await fill('Password', 'the password');
  press(/Log in/);
}

async function confirm() {
  await screen.findByText(/You are logged in as .*@/);
  press('Confirm new address');
}

test('AC15_openingTheLinkRemovesItsTokenAndChangesNothing', async () => {
  const router = openLink();

  await screen.findByText(new RegExp(`You are logged in as ${OLD_EMAIL}`));

  expect(router.state.location.hash).toBe('');
  expect(router.state.historyAction).toBe('REPLACE');
  expect(confirmEmailChange).not.toHaveBeenCalled();
});

test('AC15_theUserConfirmsAndSeesTheNewAddress', async () => {
  openLink();
  await screen.findByText(new RegExp(`You are logged in as ${OLD_EMAIL}`));
  accountIs('new@example.com');

  await confirm();

  expect(await screen.findByText('You now log in with new@example.com.')).toBeInTheDocument();
  expect(confirmEmailChange).toHaveBeenCalledWith({ body: { token: 'the-token' } });
});

test('AC15_aGuestLogsInWithACodeAndFinishesWithoutOpeningTheLinkAgain', async () => {
  visitorIs('GUEST');
  const router = openLink();
  await screen.findByRole('heading', { name: 'Log in to confirm' });
  visitorIs('USER', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE']);
  await logInAs(OLD_EMAIL);
  await screen.findByLabelText('Code from your app');
  visitorIs('USER', 'NONE', ['TOTP', 'RECOVERY_CODE']);
  await fill('Code from your app', '123456');
  press(/Continue/);

  await confirm();

  await waitFor(() => {
    expect(confirmEmailChange).toHaveBeenCalledWith({ body: { token: 'the-token' } });
  });
  expect(router.state.location.hash).toBe('');
  expect(JSON.stringify([localStorage, sessionStorage])).not.toContain('the-token');
});

test('AC15_anAdminIsToldThatTheLinkIsForAUser', async () => {
  visitorIs('ADMIN');
  openLink();

  expect(
    await screen.findByRole('heading', { name: 'This link is for a User account' }),
  ).toBeInTheDocument();
  expect(screen.getByText(/logging in here ends that/)).toBeInTheDocument();
  expect(confirmEmailChange).not.toHaveBeenCalled();
});

test('AC15_anotherUserIsToldWhoTheyAreAndCanSwitchWithoutLosingTheLink', async () => {
  accountIs('someone-else@example.com');
  vi.mocked(confirmEmailChange).mockRejectedValueOnce({ code: 'LINK_INVALID', detail: 'No.' });
  openLink();
  await confirm();
  expect(await screen.findByRole('alert')).toHaveTextContent(
    'belongs to another account. You are logged in as someone-else@example.com.',
  );
  visitorIs('GUEST');

  press('Use another account');
  await screen.findByRole('heading', { name: 'Log in to confirm' });
  visitorIs('USER');
  accountIs(OLD_EMAIL);
  await logInAs(OLD_EMAIL);
  await screen.findByText(new RegExp(`You are logged in as ${OLD_EMAIL}`));
  await confirm();

  expect(await screen.findByText(/You now log in with/)).toBeInTheDocument();
  expect(confirmEmailChange).toHaveBeenLastCalledWith({ body: { token: 'the-token' } });
});

test('AC15_anAddressThatGotAnAccountInTheMeantimeIsExplained', async () => {
  vi.mocked(confirmEmailChange).mockRejectedValue({ code: 'EMAIL_IN_USE', detail: 'No.' });
  openLink();

  await confirm();

  expect(
    await screen.findByRole('heading', { name: 'This address already has an account' }),
  ).toBeInTheDocument();
});

test('AC20_aFailedRequestCanBeTriedAgain', async () => {
  vi.mocked(confirmEmailChange).mockRejectedValueOnce(new Error('offline'));
  openLink();
  await confirm();
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');

  press('Confirm new address');

  expect(await screen.findByText(/You now log in with/)).toBeInTheDocument();
});

test('AC15_withoutATokenThePageSaysToOpenTheLinkAgain', async () => {
  openLink('');

  expect(await screen.findByRole('heading', { name: 'Open the link again' })).toBeInTheDocument();
});
