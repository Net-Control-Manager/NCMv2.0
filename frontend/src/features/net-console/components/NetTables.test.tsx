import { screen, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { getSystemInfo } from '../../../api';
import { press } from '../../../testing/form';
import { answer } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { NetConsolePage } from './NetConsolePage';

vi.mock('../../../api');

beforeEach(() => {
  vi.mocked(getSystemInfo).mockResolvedValue(answer({ name: 'NCM', version: '1.2.3' }));
});

function openTable(hash: string, name: string) {
  const router = createMemoryRouter([{ path: '/nets/sample', element: <NetConsolePage /> }], {
    initialEntries: [`/nets/sample${hash}`],
  });
  renderWithQueryClient(<RouterProvider router={router} />);
  const table = within(screen.getByRole('table', { name }));
  /** The values of one column, without the short label of a phone. */
  function column(title: string) {
    const index = table
      .getAllByRole('columnheader')
      .findIndex((header) => header.textContent.startsWith(title));
    const [, ...rows] = table.getAllByRole('row');
    return rows.map((row) => within(row).getAllByRole('cell')[index]?.lastChild?.textContent);
  }
  return { table, column, address: () => router.createHref(router.state.location) };
}

const IN_ORDER_OF_ARRIVAL = Array.from('ABCDEFGHJK').map((letter) => `N0${letter.repeat(3)}`);

test('AC10_theStationsStartInTheOrderInWhichTheyCheckedIn', () => {
  const { table, column } = openTable('', 'Active Stations');

  expect(table.getByRole('columnheader', { name: 'Time IN' })).toHaveAttribute(
    'aria-sort',
    'ascending',
  );
  expect(column('Callsign')).toEqual(IN_ORDER_OF_ARRIVAL);
});

test.each([
  ['Role', 'CAPTAIN', 'TL'],
  ['Mode', 'DIGITAL', 'VOICE'],
  ['Status', 'ARRIVED', 'OUT'],
  ['Traffic', 'BULLETIN', 'TRAFFIC'],
  ['Callsign', 'N0AAA', 'N0KKK'],
  ['First Name', 'Alex', 'Kai'],
  ['Last Name', 'Demo', 'Testcase'],
])('AC10_stationsAreSortedBy %s', (title, first, last) => {
  const { column, address } = openTable('', 'Active Stations');
  const requests = vi.mocked(getSystemInfo).mock.calls.length;

  press(title);
  expect(column(title).at(0)).toBe(first);
  expect(column(title).at(-1)).toBe(last);

  press(title);
  expect(column(title).at(0)).toBe(last);
  expect(column(title).at(-1)).toBe(first);
  expect(address()).toBe('/nets/sample');
  expect(getSystemInfo).toHaveBeenCalledTimes(requests);
});

test('AC10_stationsAreSortedByTheirTimesAndThoseStillInAreLast', () => {
  const { column } = openTable('', 'Active Stations');

  press('Time IN');
  expect(column('Callsign')).toEqual(IN_ORDER_OF_ARRIVAL.toReversed());

  press('Time OUT');
  expect(column('Callsign').at(0)).toBe('N0GGG');
  press('Time OUT');
  expect(column('Callsign').at(0)).toBe('N0GGG');
});

test('AC10_theTimelineStartsWithTheOldestAndIsSortedByTimeOnly', () => {
  const { table, column } = openTable('#timeline', 'Net Timeline');
  expect(column('Remarks').at(0)).toBe('Net opened');
  expect(column('Remarks').at(-1)).toBe('Checked out');
  expect(table.getAllByRole('button')).toHaveLength(1);

  press('Date/Time');

  expect(column('Remarks').at(0)).toBe('Checked out');
  expect(column('Remarks').at(-1)).toBe('Net opened');
});

test('AC11_aStationsCardNamesItsTimes', () => {
  const { table } = openTable('', 'Active Stations');

  const card = within(table.getByRole('row', { name: /N0GGG/ }));
  expect(card.getByText('In')).toBeInTheDocument();
  expect(card.getByText('Out')).toBeInTheDocument();
  const stillIn = within(table.getByRole('row', { name: /N0AAA/ }));
  expect(stillIn.queryByText('Out')).not.toBeInTheDocument();
});
