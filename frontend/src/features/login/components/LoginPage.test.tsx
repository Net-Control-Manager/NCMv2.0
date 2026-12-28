import { screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { enterSecondFactor, logIn, sendLoginCode } from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { LoginPage } from './LoginPage';

vi.mock('../../../api');

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(logIn).mockResolvedValue(answer(undefined));
  vi.mocked(enterSecondFactor).mockResolvedValue(answer(undefined));
  vi.mocked(sendLoginCode).mockResolvedValue(answer(undefined));
});

function openLoginPage() {
  const router = createMemoryRouter(
    [
      { path: '/', element: <p>Home page</p> },
      { path: '/login', element: <LoginPage /> },
    ],
    { initialEntries: ['/login'] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
}

async function enterPassword() {
  await fill('Email address', 'user@example.com');
  await fill('Password', 'secret password');
}

test('AC11_aUserLogsInWithEmailAndPassword', async () => {
  visitorIs('GUEST');
  openLoginPage();
  await enterPassword();
  visitorIs('USER');

  press(/Log in/);

  expect(await screen.findByText('Home page')).toBeInTheDocument();
  expect(logIn).toHaveBeenCalledWith({
    body: { email: 'user@example.com', password: 'secret password' },
  });
});

test.each([
  ['PASSWORD_WRONG', "The email address or password isn't right."],
  ['LOGIN_PAUSED', 'Too many wrong attempts. Try again in 15 minutes.'],
  ['TOO_MANY_REQUESTS', 'Too many attempts from your network. Wait a minute, then try again.'],
])('AC11_shows why a login got %s', async (code, detail) => {
  visitorIs('GUEST');
  vi.mocked(logIn).mockRejectedValue({ code, detail });
  openLoginPage();
  await enterPassword();

  press(/Log in/);

  expect(await screen.findByRole('alert')).toHaveTextContent(detail);
});

test('AC4_theLoginPageDoesNotMentionAdminsAndShowsAnAdminTheForm', async () => {
  visitorIs('ADMIN');
  openLoginPage();

  expect(await screen.findByLabelText('Password')).toBeInTheDocument();
  expect(document.body).not.toHaveTextContent(/admin/i);
  for (const link of screen.getAllByRole('link')) {
    expect(link.getAttribute('href')).not.toMatch(/admin/);
  }
});

test('AC12_offersOnlyTheMethodsTheUserHas', async () => {
  visitorIs('USER', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE']);
  openLoginPage();

  expect(await screen.findByLabelText('Code from your app')).toHaveFocus();
  expect(screen.getByRole('button', { name: 'Use a recovery code' })).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Email me a code' })).not.toBeInTheDocument();
});

test('AC12_sendsAnEmailCodeOnlyWhenTheUserAsksForIt', async () => {
  visitorIs('USER', 'SECOND_FACTOR', ['EMAIL']);
  openLoginPage();
  await screen.findByRole('button', { name: 'Email me a code' });
  expect(screen.queryByRole('textbox')).not.toBeInTheDocument();
  expect(sendLoginCode).not.toHaveBeenCalled();

  press('Email me a code');
  await fill('Code from your email', '123456');
  visitorIs('USER');
  press(/Continue/);

  expect(await screen.findByText('Home page')).toBeInTheDocument();
  expect(sendLoginCode).toHaveBeenCalledTimes(1);
  expect(enterSecondFactor).toHaveBeenCalledWith({ body: { method: 'EMAIL', code: '123456' } });
});

test('AC12_canChangeFromTheAppToEmailAndAskForANewCode', async () => {
  visitorIs('USER', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE', 'EMAIL']);
  openLoginPage();
  await screen.findByLabelText('Code from your app');
  press('Email me a code');
  await fill('Code from your email', 'old code');

  press('Send a new code');

  await waitFor(() => {
    expect(screen.getByLabelText('Code from your email')).toHaveValue('');
  });
  expect(sendLoginCode).toHaveBeenCalledTimes(2);
  expect(screen.getByRole('button', { name: 'Use your authenticator app' })).toBeInTheDocument();
});

test('AC24_afterAResetSaysWhyThereAreNoEmailCodesAndWhatToUse', async () => {
  visitorIs('USER', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE'], true);
  openLoginPage();

  expect(await screen.findByLabelText('Code from your app')).toHaveFocus();
  expect(screen.getByText(/Your password was reset by email/)).toHaveTextContent(
    /Use a code from your authenticator app or a recovery code/,
  );
  expect(screen.getByRole('button', { name: 'Use a recovery code' })).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: 'Email me a code' })).not.toBeInTheDocument();
});

test('AC24_withoutAResetSaysNothingAboutIt', async () => {
  visitorIs('USER', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE', 'EMAIL']);
  openLoginPage();

  expect(await screen.findByText('This is the second step of your login.')).toBeInTheDocument();
  expect(screen.queryByText(/password was reset/)).not.toBeInTheDocument();
});

test('AC20_saysSoWhenTheCodeCannotBeSentAndKeepsTheOtherMethods', async () => {
  visitorIs('USER', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE', 'EMAIL']);
  vi.mocked(sendLoginCode).mockRejectedValue({
    code: 'EMAIL_NOT_SENT',
    detail: 'The email could not be sent.',
  });
  openLoginPage();
  await screen.findByLabelText('Code from your app');

  press('Email me a code');

  expect(await screen.findByRole('alert')).toHaveTextContent('The email could not be sent.');
  expect(screen.getByLabelText('Code from your app')).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Email me a code' })).toBeEnabled();
});

test('AC25_overTheLimitOfCodesSaysSoAndTheLastCodeCanStillBeEntered', async () => {
  visitorIs('USER', 'SECOND_FACTOR', ['TOTP', 'RECOVERY_CODE', 'EMAIL']);
  vi.mocked(sendLoginCode).mockRejectedValue({
    code: 'TOO_MANY_EMAIL_CODES',
    detail: 'We can email you at most 10 codes an hour.',
  });
  openLoginPage();
  await screen.findByLabelText('Code from your app');

  press('Email me a code');

  expect(await screen.findByRole('alert')).toHaveTextContent('at most 10 codes an hour');
  expect(screen.getByRole('button', { name: 'Use your authenticator app' })).toBeEnabled();
  expect(screen.getByRole('button', { name: 'Use a recovery code' })).toBeEnabled();
  await fill('Code from your email', '123456');
  visitorIs('USER');
  press(/Continue/);

  expect(await screen.findByText('Home page')).toBeInTheDocument();
  expect(enterSecondFactor).toHaveBeenCalledWith({ body: { method: 'EMAIL', code: '123456' } });
});
