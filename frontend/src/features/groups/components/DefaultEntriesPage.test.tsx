import { act, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  addDefaultEntry,
  type DefaultEntryResponse,
  enterSecondFactor,
  getBands,
  getDefaultEntries,
  type GetDefaultEntriesData,
  getGroupTypes,
  getNetTypes,
  removeDefaultEntry,
  renameDefaultEntry,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { DefaultEntriesPage } from './DefaultEntriesPage';

vi.mock('../../../api');

type Kind = GetDefaultEntriesData['query']['kind'];

const PAGE = '/admin/groups/types';
const entry = (name: string, version = 0): DefaultEntryResponse => ({ id: name, name, version });

/** What NCM has saved. Tests change it, and the page loads it again. */
let saved: Record<Kind, DefaultEntryResponse[]>;

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN', 'NONE', ['TOTP']);
  saved = {
    GROUP_TYPE: [entry('Club', 2), entry('ARES/RACES')],
    NET_TYPE: [entry('Weekly')],
    BAND: [entry('2m'), entry('160m')],
  };
  vi.mocked(getDefaultEntries).mockImplementation(({ query: { kind } }) =>
    Promise.resolve(answer(saved[kind])),
  );
});

function open(address = PAGE) {
  const router = createMemoryRouter(
    [
      { path: '/admin/groups', element: <h1>Groups</h1> },
      { path: PAGE, element: <DefaultEntriesPage /> },
    ],
    { initialEntries: ['/admin/groups', address] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

const sectionOf = async (name: string) => within(await screen.findByRole('region', { name }));

/** Without the row of the titles. */
async function namesIn(section: string) {
  const list = await sectionOf(section);
  await list.findAllByRole('cell');
  return list
    .getAllByRole('row')
    .slice(1)
    .map((row) => within(row).getAllByRole('button')[0]?.textContent);
}

test('AC5_eachListHasItsAddressAndShowsTheOrderInWhichManagersSeeIt', async () => {
  const router = open();
  expect(await namesIn('Group Types')).toEqual(['Club', 'ARES/RACES']);

  await act(() => router.navigate({ pathname: PAGE, hash: 'bands' }));

  expect(await namesIn('Bands')).toEqual(['2m', '160m']);
  expect(screen.queryByRole('region', { name: 'Group Types' })).not.toBeInTheDocument();
});

test.each([
  ['GROUP_TYPE', 'Group Type', '?new-group-type'],
  ['NET_TYPE', 'Net Type', '?new-net-type#net-types'],
  ['BAND', 'Band', '?new-band#bands'],
] as const)('AC5_anAdminAdds_%s', async (kind, name, address) => {
  const router = open(PAGE + address);
  await screen.findByRole('dialog', { name: `Create a ${name}` });
  vi.mocked(addDefaultEntry).mockImplementation(() => {
    saved[kind] = [...saved[kind], entry('New one')];
    return Promise.resolve(answer(entry('New one')));
  });

  await fill('Name', ' New one ');
  press(new RegExp(`^Create ${name}`));

  expect(await screen.findByText(`The ${name} “New one” is saved.`)).toBeInTheDocument();
  expect(addDefaultEntry).toHaveBeenCalledExactlyOnceWith({
    query: { kind },
    body: { name: 'New one' },
  });
  expect(await namesIn(`${name}s`)).toContain('New one');
  expect(router.state.location.search).toBe('');
});

test('AC6_aMissingCodeIsAskedForAndTheNameStays', async () => {
  open(`${PAGE}?new-group-type`);
  vi.mocked(addDefaultEntry).mockRejectedValueOnce({ code: 'RECENT_CODE_REQUIRED', detail: '' });
  vi.mocked(addDefaultEntry).mockResolvedValue(answer(entry('New one')));
  vi.mocked(enterSecondFactor).mockResolvedValue(answer(undefined));

  await fill('Name', 'New one');
  press(/^Create Group Type/);
  await screen.findByRole('dialog', { name: "Confirm it's you" });
  await fill('Code from your app', '123456');
  press(/Continue/);

  expect(await screen.findByText('The Group Type “New one” is saved.')).toBeInTheDocument();
  expect(addDefaultEntry).toHaveBeenCalledTimes(2);
});

test('AC5_aNameThatExistsIsRefusedAndStays', async () => {
  open(`${PAGE}?new-group-type`);
  vi.mocked(addDefaultEntry).mockRejectedValue({
    code: 'DEFAULT_ENTRY_EXISTS',
    detail: 'There is one with this name already.',
  });

  await fill('Name', 'club');
  press(/^Create Group Type/);

  expect(await screen.findByText('There is one with this name already.')).toBeInTheDocument();
  expect(screen.getByLabelText('Name')).toHaveValue('club');
});

test('AC5_anAdminRenamesAnEntryWithTheVersionThatWasShown', async () => {
  open();
  await namesIn('Group Types');
  vi.mocked(renameDefaultEntry).mockResolvedValue(answer(entry('Radio club', 3)));

  press('Edit Club');
  await fill('Name', 'Radio club');
  press(/^Save Group Type/);

  expect(await screen.findByText('The Group Type “Radio club” is saved.')).toBeInTheDocument();
  expect(renameDefaultEntry).toHaveBeenCalledExactlyOnceWith({
    path: { entryId: 'Club' },
    query: { kind: 'GROUP_TYPE', version: 2 },
    body: { name: 'Radio club' },
  });
});

test('AC5_ifAnotherAdminRenamedItFirstBothNamesAreShown', async () => {
  open();
  await namesIn('Group Types');
  press('Edit Club');
  await fill('Name', 'Mine');
  vi.mocked(renameDefaultEntry).mockRejectedValue({ code: 'CONFLICT', detail: 'Changed.' });
  saved.GROUP_TYPE = [{ id: 'Club', name: 'Theirs', version: 7 }];

  press(/^Save Group Type/);

  expect(await screen.findByText(/Saved now: “Theirs”/)).toBeInTheDocument();
  expect(screen.getByLabelText('Name')).toHaveValue('Mine');
  press(/^Save Group Type/);
  await waitFor(() => {
    expect(renameDefaultEntry).toHaveBeenLastCalledWith(
      expect.objectContaining({ query: { kind: 'GROUP_TYPE', version: 7 } }),
    );
  });
});

test('AC5_removingSaysThatTheEntryStaysWhereItIsUsed', async () => {
  open(`${PAGE}#bands`);
  await namesIn('Bands');
  vi.mocked(removeDefaultEntry).mockResolvedValue(answer(undefined));

  press('Remove 160m');
  const question = await screen.findByRole('dialog', { name: 'Remove this Band?' });
  expect(question).toHaveTextContent('stays where Groups and Net Templates already use it');
  saved.BAND = [entry('2m')];
  press('Remove Band');

  expect(await screen.findByText('The Band “160m” is removed.')).toBeInTheDocument();
  expect(removeDefaultEntry).toHaveBeenCalledExactlyOnceWith({
    path: { entryId: '160m' },
    query: { kind: 'BAND', version: 0 },
  });
  expect(await namesIn('Bands')).toEqual(['2m']);
});

test('AC5_thePageNeverUsesTheEndpointsOfUsers', async () => {
  open();
  await namesIn('Group Types');

  for (const endpoint of [getGroupTypes, getNetTypes, getBands]) {
    expect(endpoint).not.toHaveBeenCalled();
  }
});
