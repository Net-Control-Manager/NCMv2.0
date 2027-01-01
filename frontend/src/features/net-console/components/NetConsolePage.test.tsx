import { act, fireEvent, screen, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { getSystemInfo } from '../../../api';
import { answer } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { NetConsolePage } from './NetConsolePage';

vi.mock('../../../api');

const PAGE = '/nets/sample';
const TITLES = {
  '#stations': 'Active Stations',
  '#timeline': 'Net Timeline',
  '#map': 'Net Map',
  '#weather': 'Weather Conditions',
  '#net-info': 'Net Information',
};

beforeEach(() => {
  vi.mocked(getSystemInfo).mockResolvedValue(answer({ name: 'NCM', version: '1.2.3' }));
});

function openNet(rest = '') {
  const router = createMemoryRouter([{ path: PAGE, element: <NetConsolePage /> }], {
    initialEntries: [PAGE + rest],
  });
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

function sectionLink(name: string) {
  return within(screen.getByRole('navigation')).getByRole('link', { name });
}

/** The sections in the page, and whether someone can see them. */
function expectOnlyVisibleSection(title: string) {
  for (const other of Object.values(TITLES)) {
    const heading = screen.getByRole('heading', { level: 2, name: other, hidden: true });
    if (other === title) expect(heading).toBeVisible();
    else expect(heading).not.toBeVisible();
  }
}

test('AC7_showsTheNetAndSaysThatItIsMadeUp', () => {
  openNet();

  expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
    'NCM Development Chat (2025-11-02 @ 13:42 CDT)',
  );
  expect(screen.getByText('Net #10000')).toBeVisible();
  expect(screen.getByText(/This net is made up/)).toHaveTextContent('Sample data.');
});

test('AC7_controlsThatNeedTheServerAreDisabledWithTheReason', () => {
  openNet();

  for (const group of ['Check in a Station', 'Enter a command', 'Refresh']) {
    const controls = screen.getByRole('group', { name: group });
    expect(controls).toBeDisabled();
    expect(controls).toHaveAccessibleDescription(/Nothing here can be changed or saved/);
  }
  for (const field of ['Callsign', 'Name', 'Traffic', 'Command']) {
    expect(screen.getByRole('textbox', { name: field })).toBeDisabled();
  }
  expect(screen.getByRole('button', { name: 'Check In' })).toBeDisabled();
  expect(screen.getByRole('button', { name: 'Refresh Stations' })).toBeDisabled();
  expect(screen.getByRole('combobox', { name: 'Refresh interval' })).toBeDisabled();
});

test.each(Object.entries(TITLES))('AC8_theAddress %s opens "%s"', (hash, title) => {
  openNet(hash);

  expectOnlyVisibleSection(title);
});

test.each(['', '#', '#nothing', '#a"b'])('AC8_theAddress "%s" opens the Stations', (hash) => {
  openNet(hash);

  expectOnlyVisibleSection('Active Stations');
  expect(sectionLink('Stations')).toHaveAttribute('aria-current', 'true');
});

test('AC8_changingTheSectionKeepsTheRestOfTheAddressAndBackWorks', async () => {
  const router = openNet('?compact');

  fireEvent.click(sectionLink('Net Info'));
  expectOnlyVisibleSection('Net Information');
  expect(sectionLink('Net Info')).toHaveAttribute('aria-current', 'true');
  expect(sectionLink('Stations')).not.toHaveAttribute('aria-current');
  expect(router.state.location).toMatchObject({ search: '?compact', hash: '#net-info' });

  await act(async () => router.navigate(-1));
  expect(router.state.location).toMatchObject({ search: '?compact', hash: '' });
  expectOnlyVisibleSection('Active Stations');
});
