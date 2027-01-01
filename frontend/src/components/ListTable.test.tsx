import { createColumnHelper } from '@tanstack/react-table';
import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { useState } from 'react';
import { expect, test, vi } from 'vitest';
import { z } from 'zod';
import { useRowEditor } from '../hooks/useRowEditor';
import { useTableState } from '../hooks/useTableState';
import type { TABLE_FEATURES } from '../lib/tableFeatures';
import { fill, press } from '../testing/form';
import { ListTable } from './ListTable';
import { TableFilter } from './TableFilter';
import { TableSearch } from './TableSearch';
import { TextField } from './TextField';

interface Radio {
  id: string;
  name: string;
  isOn: boolean;
}

const column = createColumnHelper<typeof TABLE_FEATURES, Radio>();
const COLUMNS = column.columns([
  column.accessor('name', {
    header: 'Name',
    meta: {
      editField: (formId) => (
        <TextField form={formId} name="name" label="Name" isLabelHidden autoFocus />
      ),
    },
  }),
  column.accessor('isOn', {
    header: 'Power',
    enableSorting: false,
    cell: ({ getValue, row }) => (
      <input type="checkbox" aria-label={row.original.name} defaultChecked={getValue()} />
    ),
  }),
]);
const RADIOS: Radio[] = [
  { id: '1', name: 'Base', isOn: true },
  { id: '2', name: 'Mobile', isOn: false },
];
const schema = z.object({ name: z.string().min(1, 'Enter a name.') });

const askedFor = vi.fn();
const save = vi.fn<(id: string, values: z.infer<typeof schema>) => Promise<object | undefined>>();

/** Two of five entries on each page, as an API would answer. */
function RadioList({ radios = RADIOS, totalPages = 3 }) {
  const tableState = useTableState({ id: 'name', desc: false }, { text: '', power: 'all' });
  const { startEditing, rowEditor } = useRowEditor(schema, save);
  const [version, setVersion] = useState(0);
  askedFor({ ...tableState.filters, ...tableState.pageQuery });

  return (
    <>
      <ListTable
        label="Radios"
        columns={COLUMNS}
        list={{
          data: {
            content: radios.map((radio) => ({ ...radio })),
            page: { number: tableState.page, size: 2, totalPages, totalElements: radios.length },
          },
          isError: false,
        }}
        tableState={tableState}
        rowEditor={rowEditor}
        rowActions={({ id, name }) => (
          <button
            type="button"
            onClick={() => {
              startEditing(id, { name });
            }}
          >
            Edit {name}
          </button>
        )}
        controls={
          <>
            <TableSearch
              label="Search radios"
              onSearch={(text) => {
                tableState.changeFilters({ text });
              }}
            />
            <TableFilter
              label="Power"
              value={tableState.filters.power}
              options={{ all: 'All', on: 'On' }}
              onChange={(power) => {
                tableState.changeFilters({ power });
              }}
            />
          </>
        }
      />
      <button
        type="button"
        onClick={() => {
          setVersion(version + 1);
        }}
      >
        Load again
      </button>
    </>
  );
}

function rowOf(name: string) {
  return within(screen.getByRole('checkbox', { name }).closest('tr') as HTMLElement);
}

test('AC2_sortingAsksTheServerForTheFirstPageInThatOrder', () => {
  render(<RadioList />);
  expect(askedFor).toHaveBeenLastCalledWith({
    text: '',
    power: 'all',
    page: 0,
    sort: ['name,asc'],
  });
  const header = screen.getByRole('columnheader', { name: 'Name' });
  expect(header).toHaveAttribute('aria-sort', 'ascending');
  press('Next');

  press('Name');

  expect(header).toHaveAttribute('aria-sort', 'descending');
  expect(askedFor).toHaveBeenLastCalledWith(
    expect.objectContaining({ page: 0, sort: ['name,desc'] }),
  );
  press('Name');
  expect(header).toHaveAttribute('aria-sort', 'ascending');
});

test('AC2_aColumnThatTheServerCannotSortByHasNoButton', () => {
  render(<RadioList />);

  const header = within(screen.getByRole('columnheader', { name: 'Power' }));
  expect(header.queryByRole('button')).not.toBeInTheDocument();
});

test('AC2_searchAndFilterAskTheServerAndStartAtTheFirstPage', async () => {
  render(<RadioList />);
  press('Next');
  expect(askedFor).toHaveBeenLastCalledWith(expect.objectContaining({ page: 1 }));

  await fill('Search radios', ' base ');
  press(/Search/);
  await waitFor(() => {
    expect(askedFor).toHaveBeenLastCalledWith(expect.objectContaining({ text: 'base', page: 0 }));
  });

  press('Next');
  fireEvent.change(screen.getByRole('combobox', { name: 'Power' }), { target: { value: 'on' } });
  expect(askedFor).toHaveBeenLastCalledWith(
    expect.objectContaining({ text: 'base', power: 'on', page: 0 }),
  );
});

test('AC2_theSearchIsNeitherInTheAddressNorKeptByTheBrowser', async () => {
  render(<RadioList />);

  await fill('Search radios', 'someone@example.com');
  press(/Search/);
  await waitFor(() => {
    expect(askedFor).toHaveBeenLastCalledWith(
      expect.objectContaining({ text: 'someone@example.com' }),
    );
  });

  expect(window.location.href).not.toContain('someone');
  expect(screen.getByRole('searchbox')).toHaveAttribute('autocomplete', 'off');
});

test('AC2_theButtonsForTheOtherPagesEndAtTheFirstAndTheLastPage', () => {
  render(<RadioList />);
  expect(screen.getByRole('status')).toHaveTextContent('2 entries, page 1 of 3');
  expect(screen.getByRole('button', { name: 'Previous' })).toBeDisabled();

  press('Next');
  press('Next');

  expect(screen.getByRole('status')).toHaveTextContent('page 3 of 3');
  expect(screen.getByRole('button', { name: 'Next' })).toBeDisabled();
  press('Previous');
  expect(screen.getByRole('status')).toHaveTextContent('page 2 of 3');
});

test('AC2_aListThatBecameShorterLeadsBackToItsLastPage', () => {
  const { rerender } = render(<RadioList />);
  press('Next');
  press('Next');

  rerender(<RadioList totalPages={1} />);
  press('Previous');

  expect(askedFor).toHaveBeenLastCalledWith(expect.objectContaining({ page: 0 }));
});

test('AC2_anEmptyListSaysSo', () => {
  render(<RadioList radios={[]} totalPages={0} />);

  expect(screen.getByRole('status')).toHaveTextContent('Nothing found.');
  expect(screen.queryByRole('button', { name: 'Next' })).not.toBeInTheDocument();
});

test('AC2_aRowIsEditedInPlaceAndTheFocusComesBack', async () => {
  save.mockResolvedValue({});
  render(<RadioList />);

  press('Edit Base');
  const field = screen.getByRole('textbox', { name: 'Name' });
  expect(field).toHaveFocus();
  expect(field).toHaveValue('Base');
  expect(rowOf('Mobile').queryByRole('textbox')).not.toBeInTheDocument();
  await fill('Name', 'Portable');
  // What the browser does when Enter is pressed in the field.
  fireEvent.submit((field as HTMLInputElement).form as HTMLFormElement);

  await waitFor(() => {
    expect(screen.getByRole('button', { name: 'Edit Base' })).toHaveFocus();
  });
  expect(save).toHaveBeenCalledWith('1', { name: 'Portable' });
});

test('AC2_aRefusedChangeStaysInTheRowWithTheReason', async () => {
  save.mockRejectedValue({ code: 'NAME_USED', detail: 'This name is used.' });
  render(<RadioList />);
  press('Edit Base');

  await fill('Name', '');
  press('Save');
  expect(await screen.findByText('Enter a name.')).toBeInTheDocument();
  await fill('Name', 'Mobile');
  press('Save');

  expect(await screen.findByRole('alert')).toHaveTextContent('This name is used.');
  expect(screen.getByRole('textbox', { name: 'Name' })).toHaveValue('Mobile');
  press('Cancel');
  expect(screen.getByRole('button', { name: 'Edit Base' })).toHaveFocus();
});

test('AC2_aRowStaysOpenIfTheChangeWasNotConfirmed', async () => {
  save.mockResolvedValue(undefined);
  render(<RadioList />);
  press('Edit Base');
  await fill('Name', 'Portable');

  await act(async () => {
    press('Save');
    await Promise.resolve();
  });

  expect(screen.getByRole('textbox', { name: 'Name' })).toHaveValue('Portable');
});

test('AC2_loadingTheListAgainKeepsWhatIsTypedInARow', async () => {
  render(<RadioList />);
  press('Edit Base');
  await fill('Name', 'Portable');

  press('Load again');

  expect(screen.getByRole('textbox', { name: 'Name' })).toHaveValue('Portable');
});
