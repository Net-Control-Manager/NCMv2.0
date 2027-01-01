import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { signOutStation } from '../api';
import { press } from '../testing/form';
import { answer, visitorIs } from '../testing/mockedApi';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { SiteHeader } from './SiteHeader';

vi.mock('../api');

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('GUEST');
});

function open(path = '/login') {
  const router = createMemoryRouter([{ path: '*', element: <SiteHeader /> }], {
    initialEntries: [path],
  });
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

const menuButton = () => screen.getByRole('button', { name: 'Menu' });
const pages = () => within(screen.getByRole('navigation', { name: 'NCM pages' }));

/** Which pages the header links to, in order. */
const linkedPages = () =>
  pages()
    .getAllByRole('link')
    .map((link) => link.textContent);

function expectMenuIs(state: 'open' | 'closed') {
  expect(menuButton()).toHaveAttribute('aria-expanded', String(state === 'open'));
}

test.each([
  ['GUEST', 'NONE', ['Home'], 'Sign in'],
  ['STATION', 'NONE', ['Home'], 'Sign out'],
  ['USER', 'SECOND_FACTOR', ['Home'], 'Log out'],
  ['USER', 'NONE', ['Home'], 'Log out'],
  ['ADMIN', 'NONE', ['Home', 'Admin portal'], 'Log out'],
] as const)(
  'AC1_theHeaderFits %s who owes %s',
  async (visitor, owedStep, expectedPages, expectedButton) => {
    visitorIs(visitor, owedStep);
    open();

    expect(await screen.findByRole('button', { name: expectedButton })).toBeInTheDocument();
    expect(linkedPages()).toEqual(expectedPages);
    expect(screen.getByRole('link', { name: 'NCM' })).toHaveAttribute('href', '/');
    expect(screen.getByRole('switch', { name: 'Night mode' })).toBeInTheDocument();
  },
);

test('A32_AC1_aUserHasMyGroupsAmongThePagesAndTheAccountBesideLogOut', async () => {
  visitorIs('USER');
  open();

  const account = await screen.findByRole('link', { name: 'My Account' });
  expect(account).toHaveAttribute('href', '/account');
  expect(account.nextElementSibling).toBe(screen.getByRole('button', { name: 'Log out' }));
  // Its page comes with T5 of this sprint.
  expect(pages().getByText('My Groups')).toHaveTextContent('My Groups coming later');
});

test.each([
  ['GUEST', 'NONE', 'Sign in'],
  ['STATION', 'NONE', 'Sign out'],
  ['USER', 'SECOND_FACTOR', 'Log out'],
  ['ADMIN', 'NONE', 'Log out'],
] as const)(
  'A32_AC1_neitherGroupsNorAccountAreShownTo %s who owes %s',
  async (visitor, owedStep, button) => {
    visitorIs(visitor, owedStep);
    open();
    await screen.findByRole('button', { name: button });

    expect(screen.queryByText('My Groups')).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'My Account' })).not.toBeInTheDocument();
  },
);

test('A32_AC1_theMenuClosesAfterChoosingTheAccount', async () => {
  visitorIs('USER');
  const router = open();
  const account = await screen.findByRole('link', { name: 'My Account' });
  press('Menu');

  fireEvent.click(account);

  expectMenuIs('closed');
  await waitFor(() => {
    expect(router.state.location.pathname).toBe('/account');
  });
});

test('AC1_theHeaderShowsWhichPageIsOpen', async () => {
  const router = open('/');
  const home = pages().getByRole('link', { name: 'Home' });
  expect(home).toHaveAttribute('aria-current', 'page');

  await act(() => router.navigate('/login'));

  expect(home).not.toHaveAttribute('aria-current');
});

test('AC2_theMenuOpensAndClosesWithItsButton', () => {
  open();
  expectMenuIs('closed');
  const menuId = menuButton().getAttribute('aria-controls') ?? '';
  expect(document.getElementById(menuId)).toContainElement(screen.getByRole('navigation'));

  press('Menu');
  expectMenuIs('open');

  press('Menu');
  expectMenuIs('closed');
});

test('AC2_theMenuClosesWithEscapeAndItsButtonHasTheFocus', () => {
  open();
  press('Menu');
  const home = pages().getByRole('link', { name: 'Home' });
  home.focus();

  fireEvent.keyDown(home, { key: 'Escape' });

  expectMenuIs('closed');
  expect(menuButton()).toHaveFocus();
});

test('AC2_theMenuClosesAfterAChoice', async () => {
  const router = open();
  press('Menu');

  fireEvent.click(pages().getByRole('link', { name: 'Home' }));

  expectMenuIs('closed');
  expect(menuButton()).toHaveFocus();
  await waitFor(() => {
    expect(router.state.location.pathname).toBe('/');
  });
});

test('AC2_theMenuClosesWhenAnotherPageOpens', async () => {
  const router = open();
  press('Menu');

  await act(() => router.navigate('/signup'));

  expectMenuIs('closed');
});

test('AC2_theMenuClosesForTheSignInPopupWhichReturnsTheFocus', async () => {
  open();
  await screen.findByRole('button', { name: 'Sign in' });
  press('Menu');

  press('Sign in');
  const popup = await screen.findByRole('dialog', { name: 'Welcome to NCM!' });
  fireEvent.keyDown(popup, { key: 'Escape' });

  await waitFor(() => {
    expect(menuButton()).toHaveFocus();
  });
  expectMenuIs('closed');
});

test('AC2_theMenuClosesAfterSigningOutButStaysOpenIfThatFails', async () => {
  visitorIs('STATION', 'NONE', [], false, 'W1TST');
  vi.mocked(signOutStation).mockRejectedValueOnce(new Error('offline'));
  open();
  await screen.findByText('W1TST');
  press('Menu');

  press('Sign out');
  expect(await screen.findByRole('alert')).toBeInTheDocument();
  expectMenuIs('open');

  vi.mocked(signOutStation).mockResolvedValue(answer(undefined));
  press('Sign out');
  await waitFor(() => {
    expectMenuIs('closed');
  });
});

test('AC2_nightModeLeavesTheMenuOpen', async () => {
  open();
  press('Menu');
  const nightMode = screen.getByRole('switch', { name: 'Night mode' });
  await waitFor(() => {
    expect(nightMode).toBeEnabled();
  });

  fireEvent.click(nightMode);

  expect(nightMode).toBeChecked();
  expectMenuIs('open');
});

test('AC3_pagesThatDoNotExistYetAreShownButCannotBeOpened', () => {
  open();

  for (const label of ['Start a Net', 'Find a Net', 'Help']) {
    expect(pages().getByText(label)).toHaveTextContent(`${label} coming later`);
  }
  expect(linkedPages()).toEqual(['Home']);
});

test('AC1_theHeaderKeepsItsColorsInBothModes', () => {
  open();

  expect(screen.getByRole('banner')).toHaveAttribute('data-theme', 'night');
});
