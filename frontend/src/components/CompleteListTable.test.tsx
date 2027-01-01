import { createColumnHelper, sortFn_datetime } from '@tanstack/react-table';
import { render, screen, within } from '@testing-library/react';
import { expect, test } from 'vitest';
import type { TABLE_FEATURES } from '../lib/tableFeatures';
import { press } from '../testing/form';
import { CompleteListTable } from './CompleteListTable';

interface Repeater {
  id: number;
  name: string;
  repairedAt?: string;
}

const column = createColumnHelper<typeof TABLE_FEATURES, Repeater>();
const COLUMNS = column.columns([
  column.accessor('name', { header: 'Name', meta: { cardPlace: 'title' } }),
  column.accessor(({ repairedAt }) => repairedAt && new Date(repairedAt), {
    id: 'repairedAt',
    header: 'Time of repair',
    sortFn: sortFn_datetime,
    cell: ({ row }) => row.original.repairedAt,
    meta: { cardPlace: 'thirdLine', cardLabel: 'Repaired' },
  }),
  column.accessor('id', { header: 'Number', enableSorting: false }),
]);
const REPEATERS: Repeater[] = [
  { id: 1, name: 'North' },
  { id: 2, name: 'east', repairedAt: '2026-01-01T12:00:00.5Z' },
  { id: 3, name: 'South', repairedAt: '2026-01-01T12:00:00Z' },
  // The earliest, although its text comes last.
  { id: 4, name: 'West', repairedAt: '2026-01-01T13:00:00+02:00' },
];

function showTable(rows = REPEATERS, hasCards = false) {
  render(
    <CompleteListTable
      label="Repeaters"
      columns={COLUMNS}
      rows={rows}
      initialSort={{ id: 'name', desc: false }}
      emptyText="No repeaters yet."
      hasCards={hasCards}
    />,
  );
}

function names() {
  const [, ...rows] = screen.getAllByRole('row');
  return rows.map((row) => within(row).getAllByRole('cell')[0]?.textContent);
}

test('AC10_sortsInTheBrowserAndSaysSo', () => {
  showTable();
  const header = screen.getByRole('columnheader', { name: 'Name' });
  expect(names().join()).toMatch(/^Nameeast,NameNorth,NameSouth,NameWest$/);
  expect(header).toHaveAttribute('aria-sort', 'ascending');

  press('Name');

  expect(names().join()).toMatch(/^NameWest,NameSouth,NameNorth,Nameeast$/);
  expect(header).toHaveAttribute('aria-sort', 'descending');
});

test('AC10_timesAreSortedAsTimesAndAMissingOneIsAlwaysLast', () => {
  showTable(REPEATERS, true);

  press('Time of repair');
  expect(names()).toEqual(['West', 'South', 'east', 'North']);

  press('Time of repair');
  expect(names()).toEqual(['east', 'South', 'West', 'North']);
});

test('AC10_sortingIsNotInTheAddress', () => {
  const address = window.location.href;
  showTable();

  press('Time of repair');

  expect(window.location.href).toBe(address);
});

test('AC10_aColumnWithoutSortingHasNoButton', () => {
  showTable();

  const header = within(screen.getByRole('columnheader', { name: 'Number' }));
  expect(header.queryByRole('button')).not.toBeInTheDocument();
});

test('AC10_anEmptyListSaysSo', () => {
  showTable([]);

  expect(screen.getByRole('status')).toHaveTextContent('No repeaters yet.');
  expect(screen.queryByRole('button', { name: 'Next' })).not.toBeInTheDocument();
});

test('AC11_aCardHasOnlyItsShortLabelsAndNoneForAMissingValue', () => {
  showTable(REPEATERS, true);

  expect(screen.getAllByText('Repaired')).toHaveLength(3);
  expect(screen.queryByText('Name', { selector: 'td *' })).not.toBeInTheDocument();
  expect(screen.getAllByRole('cell')).toHaveLength(4 * 3);
  expect(screen.getByRole('columnheader', { name: 'Time of repair' })).toBeInTheDocument();
});
