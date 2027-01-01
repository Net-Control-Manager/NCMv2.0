import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { getUsedGroupTypes, type ListedGroupResponse, searchGroups } from '../../../api';
import { fill, press } from '../../../testing/form';
import { GROUP_ID } from '../../../testing/madeUpGroup';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { pageOf } from '../../../testing/pages';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { AdminGroupsPage } from './AdminGroupsPage';

vi.mock('../../../api');

const CLUB: ListedGroupResponse = {
  id: GROUP_ID,
  name: 'Example Radio Club',
  callsign: 'W1TST',
  groupType: 'Club',
  dateAdded: '2026-12-31T12:00:00Z',
  activeManagerCount: 2,
  isDeleted: false,
};
const DELETED = { ...CLUB, id: 'other', name: 'Old Club', activeManagerCount: 0, isDeleted: true };

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN');
  vi.mocked(getUsedGroupTypes).mockResolvedValue(answer(['Club', 'Own type']));
  vi.mocked(searchGroups).mockResolvedValue(answer(pageOf([CLUB, DELETED], 0, 3)));
});

function open() {
  const router = createMemoryRouter([{ path: '/admin/groups', element: <AdminGroupsPage /> }], {
    initialEntries: ['/admin/groups'],
  });
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

const choose = (label: string, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } });

test('AC1_theListShowsDeletedGroupsAndThoseWithoutAnActiveManager', async () => {
  open();

  const row = within(await screen.findByRole('row', { name: /Old Club/ }));
  expect(row.getByRole('cell', { name: 'Deleted' })).toBeInTheDocument();
  expect(row.getByRole('cell', { name: 'None' })).toBeInTheDocument();
  expect(screen.getByRole('row', { name: /W1TST Club 2 .* Active/ })).toBeInTheDocument();
});

test('AC1_theServerSearchesFiltersSortsAndPages', async () => {
  const router = open();
  await screen.findByRole('option', { name: 'Own type' });

  await fill('Name, callsign or manager', 'someone@example.com');
  press(/Search/);
  choose('Group Type', 'Own type');
  choose('Status', 'DELETED');
  choose('Managers', 'NONE');
  fireEvent.click(screen.getByRole('button', { name: /Callsign/ }));
  await waitFor(() => {
    expect(screen.getByRole('button', { name: /Next/ })).toBeEnabled();
  });
  press(/Next/);

  await waitFor(() => {
    expect(searchGroups).toHaveBeenLastCalledWith(
      expect.objectContaining({
        body: {
          text: 'someone@example.com',
          groupType: 'Own type',
          isDeleted: true,
          isWithoutActiveManager: true,
        },
        query: { page: 1, sort: ['callsign,asc'] },
      }),
    );
  });
  // nginx and the browser's history keep addresses (decision 0004).
  expect(router.state.location).toMatchObject({ search: '', hash: '' });
});

test('AC1_eachFilterCanBeTurnedAroundAndOff', async () => {
  open();
  await screen.findByRole('option', { name: 'Own type' });

  choose('Status', 'ACTIVE');
  choose('Managers', 'SOME');
  await waitFor(() => {
    expect(searchGroups).toHaveBeenLastCalledWith(
      expect.objectContaining({
        body: { text: '', isDeleted: false, isWithoutActiveManager: false },
      }),
    );
  });
  choose('Status', 'ALL');
  choose('Managers', 'ALL');

  expect(screen.getByLabelText('Status')).toHaveValue('ALL');
  expect(screen.getByLabelText('Managers')).toHaveValue('ALL');
});
