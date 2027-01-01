import { fireEvent, screen, waitFor } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import { type AccountResponse, changePreferences, getAccount } from '../../api';
import { adminActsAs, answer, visitorIs } from '../../testing/mockedApi';
import { renderWithQueryClient } from '../../testing/renderWithQueryClient';
import { applyTheme, readFirstTheme, readSavedTheme } from '../../lib/theme';
import { ThemeToggle } from './ThemeToggle';

vi.mock('../../api');

beforeEach(() => {
  vi.resetAllMocks();
  localStorage.clear();
  applyTheme(readFirstTheme());
  visitorIs('GUEST');
});

function accountHas(isDarkMode: boolean | null) {
  return answer({
    email: 'user@example.com',
    phoneNumber: null,
    isDarkMode,
  } as unknown as AccountResponse);
}

function userHas(isDarkMode: boolean | null) {
  visitorIs('USER');
  vi.mocked(getAccount).mockResolvedValue(accountHas(isDarkMode));
}

async function openToggle() {
  const visit = renderWithQueryClient(<ThemeToggle />);
  await waitFor(() => {
    expect(nightSwitch()).toBeEnabled();
  });
  return visit;
}

function nightSwitch() {
  return screen.getByRole('switch', { name: 'Night mode' });
}

function expectTheme(theme: 'day' | 'night') {
  return waitFor(() => {
    expect(document.documentElement).toHaveAttribute('data-theme', theme);
  });
}

test('the first visit is in Day mode', async () => {
  await openToggle();

  expect(document.documentElement).toHaveAttribute('data-theme', 'day');
  expect(nightSwitch()).not.toBeChecked();
});

test('AC10_clickingTheToggleSwitchesTheTheme', async () => {
  await openToggle();

  fireEvent.click(nightSwitch());
  expect(document.documentElement).toHaveAttribute('data-theme', 'night');

  fireEvent.click(nightSwitch());
  expect(document.documentElement).toHaveAttribute('data-theme', 'day');
});

test('AC10_reloadingKeepsTheChoice', async () => {
  const firstVisit = await openToggle();
  fireEvent.click(nightSwitch());
  firstVisit.unmount();

  applyTheme(readFirstTheme());
  await openToggle();

  expect(document.documentElement).toHaveAttribute('data-theme', 'night');
  expect(nightSwitch()).toBeChecked();
});

test('AC18_aNewDeviceTakesTheThemeOfTheAccount', async () => {
  userHas(true);

  await openToggle();

  await expectTheme('night');
  expect(nightSwitch()).toBeChecked();
  // The browser's own theme is still for guests.
  expect(readSavedTheme()).toBe('day');
});

test('AC18_theAccountsThemeIsThereFromTheStartOfTheNextVisit', async () => {
  userHas(true);
  const firstVisit = await openToggle();
  await expectTheme('night');
  firstVisit.unmount();
  vi.mocked(getAccount).mockReturnValue(
    new Promise<ReturnType<typeof accountHas>>(() => undefined),
  );

  expect(readFirstTheme()).toBe('night');
  renderWithQueryClient(<ThemeToggle />);
  await waitFor(() => {
    expect(getAccount).toHaveBeenCalledTimes(2);
  });

  expect(document.documentElement).toHaveAttribute('data-theme', 'night');
  expect(nightSwitch()).toBeChecked();
});

test('AC18_aUsersChoiceIsSavedToTheAccountAndNotForGuests', async () => {
  userHas(false);
  vi.mocked(changePreferences).mockResolvedValue(accountHas(true));
  await openToggle();

  fireEvent.click(nightSwitch());

  await expectTheme('night');
  expect(changePreferences).toHaveBeenCalledExactlyOnceWith({ body: { isDarkMode: true } });
  expect(readSavedTheme()).toBe('day');
  await waitFor(() => {
    expect(readFirstTheme()).toBe('night');
  });
});

test('AC18_aChoiceThatIsNotSavedIsUndone', async () => {
  userHas(false);
  vi.mocked(changePreferences).mockRejectedValue(new Error('offline'));
  await openToggle();

  fireEvent.click(nightSwitch());

  expect(await screen.findByRole('alert')).toHaveTextContent('Night mode could not be saved.');
  await expectTheme('day');
});

test.each(['GUEST', 'ADMIN'] as const)('AC18_%s has the theme of the browser', async (visitor) => {
  userHas(true);
  const userVisit = await openToggle();
  await expectTheme('night');
  userVisit.unmount();

  visitorIs(visitor);
  const nextVisit = await openToggle();
  await expectTheme('day');
  fireEvent.click(nightSwitch());
  await expectTheme('night');
  nextVisit.unmount();

  expect(readSavedTheme()).toBe('night');
  expect(changePreferences).not.toHaveBeenCalled();
});

test('AC18_aUserWhoNeverChoseKeepsTheThemeOfTheBrowser', async () => {
  localStorage.setItem('ncm-theme', 'night');
  userHas(null);

  await openToggle();

  await expectTheme('night');
  expect(changePreferences).not.toHaveBeenCalled();
});

test('A27_AC12_anAdminWhoActsAsAUserKeepsTheirThemeAndLeavesTheUsers', async () => {
  userHas(true);
  adminActsAs('user@example.com');
  await openToggle();
  await expectTheme('day');

  fireEvent.click(nightSwitch());

  await expectTheme('night');
  expect(changePreferences).not.toHaveBeenCalled();
});
