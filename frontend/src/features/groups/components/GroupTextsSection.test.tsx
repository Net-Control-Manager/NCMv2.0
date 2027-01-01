import { screen, waitFor, within } from '@testing-library/react';
import { beforeEach, describe, expect, test, vi } from 'vitest';
import {
  changeClosing,
  changePreamble,
  createClosing,
  createPreamble,
  deleteClosing,
  deletePreamble,
  getClosings,
  getGroup,
  getPreambles,
  type GroupTextResponse,
} from '../../../api';
import { fill, paste, press } from '../../../testing/form';
import { GROUP_ID, madeUpGroup } from '../../../testing/madeUpGroup';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { openGroupPage } from '../openGroupPage';
// Loaded before the tests: the first time, it can take longer than a test waits.
import '../../../components/richTextParts';

vi.mock('../../../api');

const PAGE = `/groups/${GROUP_ID}/preambles`;
const CONFLICT = { code: 'CONFLICT', detail: 'Someone else changed this first. Load it again.' };
const WEEKLY: GroupTextResponse = {
  id: 'weekly',
  name: 'Weekly',
  text: '<p>Good evening</p>',
  dateAdded: '2026-12-31T18:00:00Z',
  version: 3,
};
const GOODBYE: GroupTextResponse = { ...WEEKLY, id: 'goodbye', name: 'Goodbye' };

const tableOf = (label: string) => screen.findByRole('table', { name: label });
const namesIn = (table: HTMLElement) =>
  within(table)
    .getAllByRole('row')
    .slice(1)
    .map((row) => within(row).getAllByRole('cell')[0]?.lastChild?.textContent);
const editor = () => screen.findByRole('textbox', { name: 'Text' });

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('USER');
  vi.mocked(getGroup).mockResolvedValue(answer(madeUpGroup()));
  vi.mocked(getPreambles).mockResolvedValue(answer([WEEKLY]));
  vi.mocked(getClosings).mockResolvedValue(answer([GOODBYE]));
});

test('A35_AC1_theSectionListsPreamblesAndClosingsInTwoTables', async () => {
  openGroupPage(PAGE);

  await waitFor(async () => {
    expect(namesIn(await tableOf('Preambles'))).toEqual(['Weekly']);
  });
  expect(namesIn(await tableOf('Closings'))).toEqual(['Goodbye']);
});

test('A35_AC1_eachKindHasAButtonInTheBandOfTheSection', async () => {
  openGroupPage(PAGE);

  const preamble = await screen.findByRole('button', { name: 'Create New Preamble' });
  const closing = screen.getByRole('button', { name: 'Create New Closing' });

  expect(preamble.nextElementSibling).toBe(closing);
  press('Create New Closing');
  expect(await screen.findByRole('dialog', { name: 'Create a Closing' })).toBeInTheDocument();
});

test('A35_AC1_theAddressOfADialogOpensNothingInAnotherSection', async () => {
  openGroupPage(`/groups/${GROUP_ID}/templates?new-preamble`);

  expect(await screen.findByRole('region', { name: 'Net Templates' })).toBeInTheDocument();
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
});

test('A35_AC1_emptyTablesSaySo', async () => {
  vi.mocked(getPreambles).mockResolvedValue(answer([]));
  vi.mocked(getClosings).mockRejectedValue({ code: 'NOT_NOW', detail: 'Not now.' });
  openGroupPage(PAGE);

  expect(await screen.findByText('There are no Preambles yet.')).toBeInTheDocument();
  expect(await screen.findByText('Not now.')).toBeInTheDocument();
});

describe.each([
  {
    kind: 'Preamble',
    dialogName: 'new-preamble',
    entry: WEEKLY,
    getAll: getPreambles,
    create: createPreamble,
    change: changePreamble,
    remove: deletePreamble,
  },
  {
    kind: 'Closing',
    dialogName: 'new-closing',
    entry: GOODBYE,
    getAll: getClosings,
    create: createClosing,
    change: changeClosing,
    remove: deleteClosing,
  },
])('$kind', ({ kind, dialogName, entry, getAll, create, change, remove }) => {
  const openEntry = async () => {
    openGroupPage(PAGE);
    (await screen.findByRole('button', { name: `Edit ${entry.name}` })).click();
    await editor();
  };

  test('A35_AC2_aNewOneIsCreatedInADialogWithAnAddress', async () => {
    vi.mocked(create).mockResolvedValue(answer({ ...entry, id: 'new', name: 'Emergency' }));
    openGroupPage(`${PAGE}?${dialogName}`);
    await editor();

    press(new RegExp(`^Create ${kind}`));
    expect(await screen.findByText('Enter a name.')).toBeInTheDocument();
    expect(screen.getByText('Enter the text.')).toBeInTheDocument();
    expect(create).not.toHaveBeenCalled();

    await fill('Name', ' Emergency ');
    paste(await editor(), { 'text/html': '<b>Keep</b> <a href="https://example.org">quiet</a>' });
    press(new RegExp(`^Create ${kind}`));

    expect(await screen.findByText(`The ${kind} “Emergency” is saved.`)).toBeInTheDocument();
    expect(create).toHaveBeenCalledExactlyOnceWith({
      path: { groupId: GROUP_ID },
      body: { name: 'Emergency', text: '<p><strong>Keep</strong> quiet</p>' },
    });
  });

  test('A35_AC2_aChangeIsSentWithItsVersionAndThePageSaysThatItIsSaved', async () => {
    vi.mocked(change).mockResolvedValue(answer({ ...entry, name: 'Daily', version: 4 }));
    await openEntry();
    expect(await editor()).toHaveTextContent('Good evening');

    await fill('Name', 'Daily');
    press('Heading');
    press(new RegExp(`^Save ${kind}`));

    expect(await screen.findByText(`The ${kind} “Daily” is saved.`)).toBeInTheDocument();
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(change).toHaveBeenCalledExactlyOnceWith({
      path: { groupId: GROUP_ID, textId: entry.id },
      query: { version: 3 },
      body: { name: 'Daily', text: '<h3>Good evening</h3>' },
    });
  });

  test('A35_AC2_closingWithUnsavedTextAsksFirst', async () => {
    await openEntry();
    press('Close');
    await waitFor(() => {
      expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    });

    press(`Edit ${entry.name}`);
    await editor();
    press('Numbered list');
    press('Close');
    const question = await screen.findByRole('dialog', {
      name: `Close without saving the ${kind}?`,
    });
    expect(question).toBeInTheDocument();
    press('Keep editing');
    expect(await editor()).toHaveTextContent('Good evening');
  });

  test('A35_AC2_AC6_itIsDeletedAfterAQuestionWithItsVersion', async () => {
    vi.mocked(remove).mockResolvedValue(answer(undefined));
    openGroupPage(PAGE);
    (await screen.findByRole('button', { name: `Delete ${entry.name}` })).click();

    expect(await screen.findByRole('dialog', { name: `Delete this ${kind}?` })).toHaveTextContent(
      `You can't bring “${entry.name}” back.`,
    );
    expect(remove).not.toHaveBeenCalled();
    press(`Delete ${kind}`);

    expect(await screen.findByText(`The ${kind} “${entry.name}” is deleted.`)).toBeInTheDocument();
    expect(remove).toHaveBeenCalledExactlyOnceWith({
      path: { groupId: GROUP_ID, textId: entry.id },
      query: { version: 3 },
    });
  });

  test('A35_AC6_afterAConflictTheSavedTextIsShownAndTypedTextStays', async () => {
    const saved = { ...entry, name: 'Of others', text: '<p>Hello <em>all</em></p>', version: 7 };
    vi.mocked(change).mockRejectedValueOnce(CONFLICT).mockResolvedValue(answer(saved));
    await openEntry();
    press('Heading');
    vi.mocked(getAll).mockResolvedValue(answer([saved]));
    press(new RegExp(`^Save ${kind}`));

    expect(
      await screen.findByText(new RegExp(`Another manager changed this ${kind} first`)),
    ).toBeInTheDocument();
    expect(screen.getByText('Saved now: “Of others”')).toBeInTheDocument();
    const savedText = await screen.findByRole('group', { name: 'Saved text of “Of others”' });
    expect(savedText).toHaveTextContent('Hello all');
    expect(savedText).toHaveAttribute('contenteditable', 'false');
    expect(await editor()).toHaveTextContent('Good evening');

    press(new RegExp(`^Save ${kind}`));
    await waitFor(() => {
      expect(change).toHaveBeenLastCalledWith({
        path: { groupId: GROUP_ID, textId: entry.id },
        query: { version: 7 },
        body: { name: entry.name, text: '<h3>Good evening</h3>' },
      });
    });
  });

  test('A35_AC6_aDeletedOneCanBeCreatedAnewWithWhatWasTyped', async () => {
    vi.mocked(change).mockRejectedValue({ code: 'NOT_FOUND', detail: 'Gone.' });
    vi.mocked(create).mockResolvedValue(answer(entry));
    await openEntry();
    press('Heading');
    vi.mocked(getAll).mockResolvedValue(answer([]));
    press(new RegExp(`^Save ${kind}`));

    expect(
      await screen.findByText(new RegExp(`Another manager deleted this ${kind}`)),
    ).toBeInTheDocument();
    press(new RegExp(`^Create ${kind}`));
    await waitFor(() => {
      expect(create).toHaveBeenCalledExactlyOnceWith({
        path: { groupId: GROUP_ID },
        body: { name: entry.name, text: '<h3>Good evening</h3>' },
      });
    });
  });

  test('A35_AC6_anEntryThatSomeoneChangedIsNotDeleted', async () => {
    vi.mocked(remove).mockRejectedValue(CONFLICT);
    openGroupPage(PAGE);
    (await screen.findByRole('button', { name: `Delete ${entry.name}` })).click();
    await screen.findByRole('dialog', { name: `Delete this ${kind}?` });
    press(`Delete ${kind}`);

    expect(
      await screen.findByText(new RegExp(`changed this ${kind} first, so it isn't deleted`)),
    ).toBeInTheDocument();
  });
});
