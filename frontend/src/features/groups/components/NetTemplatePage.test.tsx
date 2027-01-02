import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  changeNetTemplate,
  createNetTemplate,
  createRollCall,
  getBands,
  getGroup,
  getNetTemplates,
  getNetTypes,
  getRollCalls,
  type NetTemplateResponse,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { GROUP_ID, madeUpGroup } from '../../../testing/madeUpGroup';
import { madeUpNetTemplate, madeUpRollCall } from '../../../testing/madeUpNetTemplate';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { GroupPage } from './GroupPage';
import { NetTemplatePage } from './NetTemplatePage';

vi.mock('../../../api');

const LIST = `/groups/${GROUP_ID}/templates`;
const NEW = `${LIST}/new`;
const MONDAY = madeUpNetTemplate();
const EDIT = `${LIST}/${MONDAY.id}`;
const CONFLICT = { code: 'CONFLICT', detail: 'Someone else changed this first. Load it again.' };
const NOT_FOUND = { code: 'NOT_FOUND', detail: "This Net Template doesn't exist." };

const entry = (name: string) => ({ id: name, name, isDefault: true });

function open(path: string) {
  const router = createMemoryRouter(
    [
      { path: '/groups', element: <h1>My Groups</h1> },
      { path: '/groups/:groupId/:section?', element: <GroupPage /> },
      { path: '/groups/:groupId/templates/:netTemplateId', element: <NetTemplatePage /> },
    ],
    { initialEntries: ['/groups', path] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

/** What NCM has saved from now on. */
function savedAre(...netTemplates: NetTemplateResponse[]) {
  vi.mocked(getNetTemplates).mockResolvedValue(answer(netTemplates));
}

const valueOf = (label: string) => screen.getByLabelText<HTMLInputElement>(label).value;
const chips = () =>
  screen
    .queryAllByRole('list', { name: 'Chosen Bands' })
    .flatMap((list) => within(list).getAllByRole('listitem'))
    .map((chip) => chip.firstChild?.textContent);

/** Band, frequency and backup of each row. */
const rows = () =>
  screen
    .queryAllByRole('group', { name: /^Frequency \d+$/ })
    .map((row) => [
      within(row).getByLabelText<HTMLSelectElement>('Band').value,
      within(row).getByLabelText<HTMLInputElement>(/requency$/).value,
      within(row).getByLabelText<HTMLInputElement>('Backup (optional)').value,
    ]);

function fillRow(number: number, label: RegExp | string, value: string) {
  const row = screen.getByRole('group', { name: `Frequency ${number.toString()}` });
  fireEvent.change(within(row).getByLabelText(label), { target: { value } });
}

async function typeBand(band: string) {
  await fill('Net Bands (optional)', band);
  press('Add');
}

async function openNewAndFill() {
  const router = open(NEW);
  await fill('Net Template name', 'Friday Net');
  await fill('Net Type', 'weekly');
  await fill('Default net name', 'Net');
  return router;
}

const sentBody = () =>
  (vi.mocked(createNetTemplate).mock.lastCall ?? vi.mocked(changeNetTemplate).mock.lastCall)?.[0]
    .body;

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('USER');
  vi.mocked(getGroup).mockResolvedValue(answer(madeUpGroup()));
  savedAre(MONDAY);
  vi.mocked(getRollCalls).mockResolvedValue(
    answer([madeUpRollCall(), madeUpRollCall({ id: 'crew', name: 'Crew' })]),
  );
  vi.mocked(getBands).mockResolvedValue(answer([entry('2m'), entry('70cm'), entry('40m')]));
  vi.mocked(getNetTypes).mockResolvedValue(answer([entry('Weekly'), entry('Weather')]));
  vi.mocked(createNetTemplate).mockResolvedValue(answer(madeUpNetTemplate()));
  vi.mocked(changeNetTemplate).mockResolvedValue(answer(madeUpNetTemplate({ version: 4 })));
});

test('A34_AC2_theEditorShowsWhatIsSavedAndChangesIt', async () => {
  const router = open(EDIT);
  expect(await screen.findByRole('heading', { level: 1, name: 'Edit Net Template' })).toBeVisible();
  expect(valueOf('Net Type')).toBe('Weekly');
  expect(chips()).toEqual(['2m', '70cm']);
  expect(rows()).toEqual([
    ['2m', '146.520 MHz', '147.000 MHz'],
    ['70cm', '443.125 MHz', ''],
  ]);
  expect(valueOf('Roll Call (optional)')).toBe('officers');
  await fill('Net Template name', 'Tuesday Net');

  press(/Save Net Template/);

  const message = await screen.findByText('The Net Template “Tuesday Net” is saved.');
  expect(message.parentElement).toHaveFocus();
  expect(router.state.location.pathname).toBe(LIST);
  expect(router.state.location.state).toBeNull();
  expect(changeNetTemplate).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID, netTemplateId: MONDAY.id },
    query: { version: 3 },
    body: {
      name: 'Tuesday Net',
      defaultNetName: '{group} on {date}',
      netType: { id: 'weekly' },
      bands: [{ id: '2m' }, { id: '70cm' }],
      frequencies: [
        { band: { id: '2m' }, frequency: '146.520 MHz', backupFrequency: '147.000 MHz' },
        { band: { id: '70cm' }, frequency: '443.125 MHz', backupFrequency: undefined },
      ],
      rollCallId: 'officers',
    },
  });
});

test('A34_AC2_theSameEditorCreatesANetTemplate', async () => {
  const router = await openNewAndFill();
  expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Create a Net Template');

  press(/^Create Net Template/);

  await screen.findByText('The Net Template “Friday Net” is saved.');
  expect(router.state.location.pathname).toBe(LIST);
  expect(createNetTemplate).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID },
    body: {
      name: 'Friday Net',
      defaultNetName: 'Net',
      netType: { id: 'Weekly' },
      bands: [],
      frequencies: [],
      rollCallId: undefined,
    },
  });
});

test('A34_AC2_leavingWithUnsavedChangesAsksFirst', async () => {
  const router = open(EDIT);
  await fill('Net Template name', 'Changed');

  fireEvent.click(screen.getByRole('link', { name: 'Back to Net Templates' }));

  expect(await screen.findByRole('dialog', { name: 'Leave without saving?' })).toBeInTheDocument();
  press('Keep editing');
  expect(router.state.location.pathname).toBe(EDIT);
  expect(valueOf('Net Template name')).toBe('Changed');

  fireEvent.click(screen.getByRole('link', { name: 'Back to Net Templates' }));
  await screen.findByRole('dialog');
  press('Leave without saving');
  await waitFor(() => {
    expect(router.state.location.pathname).toBe(LIST);
  });
  expect(changeNetTemplate).not.toHaveBeenCalled();
});

test.each([NEW, EDIT])(
  'A34_AC2_AC6_backAsksAboutARollCallWhoseDialogWasOpenedByItsAddressAt_%s',
  async (path) => {
    const router = open(`${path}?new-roll-call`);
    await fill('Roll Call name', 'Helpers');

    await act(() => router.navigate(-1));

    await screen.findByRole('dialog', { name: 'Close without saving the Roll Call?' });
    expect(screen.queryByRole('dialog', { name: 'Leave without saving?' })).not.toBeInTheDocument();
    press('Keep editing');
    expect(valueOf('Roll Call name')).toBe('Helpers');
    expect(router.state.location.pathname).toBe(path);

    await act(() => router.navigate(-1));
    await screen.findByRole('dialog', { name: 'Close without saving the Roll Call?' });
    press('Close without saving');
    expect(await screen.findByRole('heading', { name: 'My Groups' })).toBeInTheDocument();
  },
);

test('A34_AC2_AC6_theOpenRollCallIsAskedFirstAndThenThePage', async () => {
  const router = open(`${NEW}?new-roll-call`);
  await fill('Roll Call name', 'Helpers');
  await fill('Net Template name', 'Friday Net');

  await act(() => router.navigate('/groups'));
  await screen.findByRole('dialog', { name: 'Close without saving the Roll Call?' });
  press('Close without saving');
  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
  expect(router.state.location.pathname + router.state.location.search).toBe(NEW);
  expect(valueOf('Net Template name')).toBe('Friday Net');

  await act(() => router.navigate('/groups'));
  await screen.findByRole('dialog', { name: 'Leave without saving?' });
  press('Leave without saving');
  expect(await screen.findByRole('heading', { name: 'My Groups' })).toBeInTheDocument();
});

test('A34_AC2_aBandThatIsOnlyTypedCountsAsUnsaved', async () => {
  open(EDIT);
  await fill('Net Bands (optional)', '40');

  fireEvent.click(screen.getByRole('link', { name: 'Back to Net Templates' }));

  expect(await screen.findByRole('dialog', { name: 'Leave without saving?' })).toBeInTheDocument();
});

test('A34_AC2_leavingWithoutChangesAsksNothing', async () => {
  const router = open(EDIT);

  fireEvent.click(await screen.findByRole('link', { name: 'Back to Net Templates' }));

  await waitFor(() => {
    expect(router.state.location.pathname).toBe(LIST);
  });
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
});

test.each([
  `${LIST}/nowhere`,
  `${LIST}/2b0e7a52-94a2-4a55-9a4c-2f2f9a5f0b11`,
  '/groups/x/templates/new',
])('A34_AC2_%sIsNotFound', async (path) => {
  open(path);

  expect(
    await screen.findByRole('heading', { level: 1, name: "This page doesn't exist" }),
  ).toBeInTheDocument();
});

test('A34_AC2_theEditorOfAGroupOfOthersIsNotFound', async () => {
  vi.mocked(getGroup).mockRejectedValue(NOT_FOUND);
  vi.mocked(getNetTemplates).mockRejectedValue(NOT_FOUND);
  open(NEW);

  expect(
    await screen.findByRole('heading', { level: 1, name: "This page doesn't exist" }),
  ).toBeInTheDocument();
});

test('A34_AC2_ifItCannotBeLoadedItCanBeTriedAgain', async () => {
  vi.mocked(getRollCalls).mockRejectedValueOnce(new Error('offline'));
  open(EDIT);
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');

  press('Try again');

  expect(await screen.findByLabelText('Net Template name')).toHaveValue('Monday Net');
});

test('A34_AC3_eachVariableHasAButtonThatInsertsItAtTheCursor', async () => {
  open(NEW);
  await fill('Default net name', 'Our  net');
  const field = screen.getByLabelText<HTMLInputElement>('Default net name');
  field.setSelectionRange(4, 4);

  press('Group name {group}');

  expect(field).toHaveValue('Our {group} net');
  expect(field).toHaveFocus();
  expect(field.selectionStart).toBe(11);
  const buttons = within(screen.getByRole('group', { name: 'Insert a variable:' }));
  expect(buttons.getAllByRole('button').map((button) => button.textContent)).toEqual([
    'Group name {group}',
    'Group callsign {groupcall}',
    'Net Type {type}',
    'Net date {date}',
    'Primary frequency {freq}',
  ]);
});

test.each(['{time}', '{Group}', '{group', 'group}', '{da{group}te}', '{}'])(
  'A34_AC3_"%s"IsRefusedWithTheAllowedOnes',
  async (netName) => {
    await openNewAndFill();
    await fill('Default net name', netName);

    press(/^Create Net Template/);

    expect(
      await screen.findByText(
        'Use { and } only for {group}, {groupcall}, {type}, {date} and {freq}.',
      ),
    ).toBeInTheDocument();
    expect(createNetTemplate).not.toHaveBeenCalled();
  },
);

test('A34_AC3_allFiveVariablesAreAccepted', async () => {
  await openNewAndFill();
  await fill('Default net name', '{group}{groupcall} {type} {date} {freq}');

  press(/^Create Net Template/);

  await waitFor(() => {
    expect(sentBody()?.defaultNetName).toBe('{group}{groupcall} {type} {date} {freq}');
  });
});

test('A34_AC4_bandsAreChosenFromSuggestionsOrTyped', async () => {
  await openNewAndFill();
  await waitFor(() => {
    expect(document.querySelector('datalist option[value="70cm"]')).toBeInTheDocument();
  });

  // The browser puts the whole suggestion in at once.
  await fill('Net Bands (optional)', '70cm');
  expect(chips()).toEqual(['70cm']);
  await typeBand('Club repeater');
  await typeBand('2M');

  expect(chips()).toEqual(['70cm', 'Club repeater', '2m']);
  expect(valueOf('Net Bands (optional)')).toBe('');
  expect(screen.getByLabelText('Net Bands (optional)')).toHaveFocus();
  press(/^Create Net Template/);
  await waitFor(() => {
    expect(sentBody()?.bands).toEqual([{ id: '70cm' }, { name: 'Club repeater' }, { id: '2m' }]);
  });
  // The typed one is offered from now on.
  await waitFor(() => {
    expect(getBands).toHaveBeenCalledTimes(2);
  });
});

test('A34_AC4_typingANameThatASuggestionStartsWithAddsNothingByItself', async () => {
  await openNewAndFill();
  const field = screen.getByLabelText('Net Bands (optional)');

  fireEvent.input(field, { target: { value: '2m' }, inputType: 'insertText' });

  expect(field).toHaveValue('2m');
  expect(rows()).toEqual([]);
});

test('A34_AC4_aBandIsAddedOnlyOnceAlsoInCapitals', async () => {
  open(EDIT);
  await typeBand('2M');

  expect(await screen.findByText('2m is already chosen.')).toBeInTheDocument();
  expect(chips()).toEqual(['2m', '70cm']);
  expect(valueOf('Net Bands (optional)')).toBe('2M');

  await typeBand('Own');
  await typeBand('OWN');

  expect(await screen.findByText('Own is already chosen.')).toBeInTheDocument();
  expect(chips()).toEqual(['2m', '70cm', 'Own']);
});

test('A34_AC4_enterAddsABandAndSavesNothing', async () => {
  await openNewAndFill();
  await fill('Net Bands (optional)', 'Own');

  const wasLeftAlone = fireEvent.keyDown(screen.getByLabelText('Net Bands (optional)'), {
    key: 'Enter',
  });

  expect(wasLeftAlone).toBe(false);
  expect(chips()).toEqual(['Own']);
  expect(screen.getByText('Own is added.')).toHaveAttribute('role', 'status');
});

test('A34_AC4_aBandThatWasTypedButNotAddedIsNotForgotten', async () => {
  await openNewAndFill();
  await fill('Net Bands (optional)', 'Own');

  press(/^Create Net Template/);

  expect(await screen.findByText(/Press “Add” to choose this Band/)).toBeInTheDocument();
  expect(createNetTemplate).not.toHaveBeenCalled();
});

test('A34_AC4_afterRemovingABandTheFocusStaysNearIt', async () => {
  open(EDIT);
  await screen.findByLabelText('Net Template name');

  press('Remove 2m');
  expect(screen.getByRole('button', { name: 'Remove 70cm' })).toHaveFocus();
  expect(screen.getByText('2m is removed.')).toHaveAttribute('role', 'status');
  press('Remove 70cm');

  await waitFor(() => {
    expect(screen.getByLabelText('Net Bands (optional)')).toHaveFocus();
  });
  expect(screen.queryByRole('list', { name: 'Chosen Bands' })).not.toBeInTheDocument();
});

test('A34_AC5_choosingABandAddsARowAndRemovingItRemovesOnlyAnEmptyOne', async () => {
  await openNewAndFill();
  await typeBand('2m');
  await typeBand('40m');
  await typeBand('Own');
  expect(rows()).toEqual([
    ['2m', '', ''],
    ['40m', '', ''],
    ['Own', '', ''],
  ]);
  fillRow(1, 'Primary frequency', '146.520 MHz');
  fillRow(2, 'Backup (optional)', '7.200 MHz');

  press('Remove 2m');
  press('Remove 40m');
  press('Remove Own');

  expect(rows()).toEqual([
    ['2m', '146.520 MHz', ''],
    ['40m', '', '7.200 MHz'],
  ]);
});

test('A34_AC5_rowsStayRightIfBandsAndRowsAreRemovedWithoutTheFocus', async () => {
  await openNewAndFill();
  await typeBand('2m');
  await typeBand('40m');
  await typeBand('70cm');

  // `press` doesn't focus a button, just as some screen readers don't.
  press('Remove 40m');
  press('Remove 70cm');
  press('Add Frequency');
  press('Remove Frequency 1');

  expect(rows()).toEqual([['', '', '']]);
  fillRow(1, 'Band', '40m');
  fillRow(1, 'Primary frequency', '7.200 MHz');
  press(/^Create Net Template/);
  await waitFor(() => {
    expect(sentBody()?.frequencies).toEqual([
      { band: { id: '40m' }, frequency: '7.200 MHz', backupFrequency: undefined },
    ]);
  });
});

/** The same numbers in each run, so that a failure can be repeated. */
function numbersFrom(seed: number) {
  let state = seed;
  return (below: number) => {
    state = (state * 48271) % 2147483647;
    return state % below;
  };
}

test.each([
  // The first two failed while setValue changed the rows too.
  [18, false],
  [23, false],
  [3, true],
])('A34_AC5_rowsAreRightInAnyOrder%s_withFocus_%s', async (seed, hasFocus) => {
  await openNewAndFill();
  const next = numbersFrom(seed);
  const pressHere = (name: string) => {
    if (hasFocus) screen.getByRole('button', { name }).focus();
    press(name);
  };
  const BANDS = ['2m', '40m', '70cm', 'Own'];
  let chosen: string[] = [];
  let expected: string[][] = [];

  for (let step = 0; step < 40; step++) {
    const band = BANDS[next(BANDS.length)] ?? '';
    const index = next(Math.max(expected.length, 1));
    // Typing is rare: leaving a field repairs a mistake with the rows.
    const action = Math.floor(next(17) / 4);
    if (action === 0 && !chosen.includes(band)) {
      await fill('Net Bands (optional)', band);
      // The browser adds a known one at once.
      if (!chips().includes(band)) pressHere('Add');
      chosen = [...chosen, band];
      if (!expected.some(([rowBand]) => rowBand === band)) expected.push([band, '', '']);
    } else if (action === 1 && chosen.includes(band)) {
      pressHere(`Remove ${band}`);
      chosen = chosen.filter((other) => other !== band);
      expected = expected.filter(([rowBand, ...texts]) => rowBand !== band || texts.some(Boolean));
    } else if (action === 2 && expected.length < 6) {
      pressHere('Add Frequency');
      expected.push(['', '', '']);
    } else if (action === 3 && expected.length > 0) {
      pressHere(`Remove Frequency ${(index + 1).toString()}`);
      expected.splice(index, 1);
    } else if (action === 4 && expected.length > 0) {
      const text = `${step.toString()} MHz`;
      const isBackup = next(2) === 0;
      fillRow(index + 1, isBackup ? 'Backup (optional)' : /requency$/, text);
      (expected[index] ?? [])[isBackup ? 2 : 1] = text;
    }
    expect(rows()).toEqual(expected);
  }
});

test('A34_AC5_choosingABandAgainAddsNoSecondRow', async () => {
  open(EDIT);
  await screen.findByLabelText('Net Template name');
  press('Remove 2m');

  await typeBand('2m');

  expect(chips()).toEqual(['70cm', '2m']);
  expect(rows()).toHaveLength(2);
});

test('A34_AC5_moreFrequenciesCanBeAddedAndTheFirstIsThePrimaryOne', async () => {
  await openNewAndFill();
  await typeBand('2m');
  press('Add Frequency');
  fillRow(2, 'Band', '40m');
  fillRow(2, 'Frequency', '7.200 MHz');
  // The first row is empty and wouldn't be saved, so this one would be the primary frequency.
  expect(screen.getAllByLabelText('Primary frequency')).toHaveLength(1);
  expect(valueOf('Primary frequency')).toBe('7.200 MHz');

  fillRow(1, 'Frequency', '146.520 MHz');

  expect(valueOf('Primary frequency')).toBe('146.520 MHz');
  press(/^Create Net Template/);
  await waitFor(() => {
    expect(sentBody()?.frequencies).toEqual([
      { band: { id: '2m' }, frequency: '146.520 MHz', backupFrequency: undefined },
      { band: { id: '40m' }, frequency: '7.200 MHz', backupFrequency: undefined },
    ]);
  });
});

test('A34_AC5_emptyRowsAreNotSavedAndIncompleteOnesAreRefused', async () => {
  await openNewAndFill();
  await typeBand('2m');
  press('Add Frequency');
  fillRow(2, 'Backup (optional)', '7.200 MHz');

  press(/^Create Net Template/);
  expect(await screen.findByText('Enter a frequency.')).toBeInTheDocument();
  expect(screen.getByText('Choose a Band.')).toBeInTheDocument();
  expect(createNetTemplate).not.toHaveBeenCalled();

  press('Remove Frequency 2');
  press(/^Create Net Template/);
  await waitFor(() => {
    expect(sentBody()).toMatchObject({ bands: [{ id: '2m' }], frequencies: [] });
  });
});

test('A34_AC6_aNetTemplateCanHaveNoRollCall', async () => {
  open(EDIT);
  fireEvent.change(await screen.findByLabelText('Roll Call (optional)'), { target: { value: '' } });

  press(/Save Net Template/);

  await waitFor(() => {
    expect(sentBody()).toHaveProperty('rollCallId', undefined);
  });
});

test('A34_AC6_aRollCallCreatedInTheEditorIsChosenAndEverythingTypedStays', async () => {
  const router = await openNewAndFill();
  await typeBand('Own');
  fillRow(1, 'Primary frequency', '146.520 MHz');
  press('Create New Roll Call');
  const dialog = within(await screen.findByRole('dialog', { name: 'Create a Roll Call' }));
  expect(router.state.location.search).toBe('?new-roll-call');
  await fill('Roll Call name', 'Helpers');
  const helpers = madeUpRollCall({ id: 'helpers', name: 'Helpers' });
  vi.mocked(createRollCall).mockResolvedValue(answer(helpers));
  vi.mocked(getRollCalls).mockResolvedValue(answer([helpers, madeUpRollCall()]));

  fireEvent.click(dialog.getByRole('button', { name: /Create Roll Call/ }));

  expect(await screen.findByText('The Roll Call “Helpers” is chosen.')).toBeInTheDocument();
  expect(screen.getByLabelText('Roll Call (optional)')).toHaveDisplayValue('Helpers');
  expect(valueOf('Net Template name')).toBe('Friday Net');
  expect(chips()).toEqual(['Own']);
  expect(rows()).toEqual([['Own', '146.520 MHz', '']]);
  expect(createNetTemplate).not.toHaveBeenCalled();
  press(/^Create Net Template/);
  await waitFor(() => {
    expect(sentBody()?.rollCallId).toBe('helpers');
  });
});

test('A34_AC8_aRollCallThatSomeoneDeletesMeanwhileIsNotSentAgain', async () => {
  await openNewAndFill();
  fireEvent.change(screen.getByLabelText('Roll Call (optional)'), { target: { value: 'crew' } });
  vi.mocked(createNetTemplate).mockRejectedValueOnce({
    code: 'ROLL_CALL_UNKNOWN',
    detail: "This Roll Call can't be chosen any more. Choose another one.",
  });
  vi.mocked(getRollCalls).mockResolvedValue(answer([madeUpRollCall()]));

  press(/^Create Net Template/);

  expect(
    await screen.findByText(/Someone else deleted the Roll Call that was chosen here/),
  ).toBeInTheDocument();
  expect(screen.getByLabelText('Roll Call (optional)')).toHaveDisplayValue('No Roll Call');
  expect(valueOf('Net Template name')).toBe('Friday Net');
  press(/^Create Net Template/);
  await screen.findByText('The Net Template “Friday Net” is saved.');
  expect(sentBody()).toHaveProperty('rollCallId', undefined);
});

test('A34_AC9_afterAConflictTheTypingStaysAndThePageSaysWhatWouldBeReplaced', async () => {
  open(EDIT);
  await fill('Net Template name', 'Mine');
  await typeBand('40m');
  fillRow(3, 'Frequency', '7.200 MHz');
  vi.mocked(changeNetTemplate).mockRejectedValueOnce(CONFLICT);
  // Someone deleted the Roll Call and changed more.
  savedAre(
    madeUpNetTemplate({
      name: 'Theirs',
      defaultNetName: 'New',
      bands: [{ id: '2m', name: '2m', isRemoved: false }],
      rollCallId: undefined,
      version: 8,
    }),
  );

  press(/Save Net Template/);

  expect(await screen.findByRole('alert')).toHaveTextContent(
    "Someone else changed this Net Template first, so your changes aren't saved yet.",
  );
  const replaced = screen.getAllByRole('listitem').map((item) => item.textContent);
  expect(replaced).toContain('Net Template name: Theirs');
  expect(replaced).toContain('Net Bands: 2m');
  expect(replaced).toContain(
    'Net Frequencies: 146.520 MHz (2m), backup 147.000 MHz\n443.125 MHz (70cm), no backup',
  );
  expect(
    screen.getByText('Changed by them, and already shown here: Default net name, Roll Call.'),
  ).toBeInTheDocument();
  expect(valueOf('Net Template name')).toBe('Mine');
  expect(valueOf('Default net name')).toBe('New');
  expect(chips()).toEqual(['2m', '70cm', '40m']);
  expect(rows()[2]).toEqual(['40m', '7.200 MHz', '']);

  press(/Save Net Template/);
  await screen.findByText('The Net Template “Mine” is saved.');
  expect(changeNetTemplate).toHaveBeenLastCalledWith(
    expect.objectContaining({ query: { version: 8 } }),
  );
});

test('A34_AC9_aDeletedNetTemplateCanBeCreatedAnewWithWhatWasTyped', async () => {
  open(EDIT);
  await fill('Net Template name', 'Mine');
  vi.mocked(changeNetTemplate).mockRejectedValue(NOT_FOUND);
  savedAre();

  press(/Save Net Template/);

  expect(await screen.findByRole('alert')).toHaveTextContent(
    'Someone else deleted this Net Template.',
  );
  expect(valueOf('Net Template name')).toBe('Mine');
  press(/^Create Net Template/);
  await screen.findByText('The Net Template “Mine” is saved.');
  expect(createNetTemplate).toHaveBeenCalledOnce();
});

test('A34_AC9_bandsThatTheGroupUsesElsewhereAreOfferedWithTheirId', async () => {
  savedAre(
    MONDAY,
    madeUpNetTemplate({
      id: 'other',
      netType: { id: 'theirs', name: 'Picnic', isRemoved: false },
      bands: [{ id: 'their-band', name: 'Hill repeater', isRemoved: false }],
      frequencies: [],
    }),
  );
  await openNewAndFill();
  await fill('Net Type', 'picnic');
  await typeBand('hill repeater');

  press(/^Create Net Template/);

  await waitFor(() => {
    expect(sentBody()).toMatchObject({
      netType: { id: 'theirs' },
      bands: [{ id: 'their-band' }],
    });
  });
});

/** With its name only, NCM saves it as the User's own one. With its ID, NCM would refuse it. */
test('A37_AC5_aRemovedEntryOfAnotherNetTemplateIsNotOffered', async () => {
  savedAre(
    madeUpNetTemplate({
      id: 'other',
      netType: { id: 'old-type', name: 'Old Type', isRemoved: true },
      bands: [{ id: 'old-band', name: 'Old Band', isRemoved: true }],
      frequencies: [],
    }),
  );
  await openNewAndFill();
  await fill('Net Type', 'Old Type');
  await typeBand('Old Band');

  press(/^Create Net Template/);

  await waitFor(() => {
    expect(sentBody()).toMatchObject({
      netType: { name: 'Old Type' },
      bands: [{ name: 'Old Band' }],
    });
  });
});

test('A37_AC5_aNetTemplateKeepsItsRemovedEntries', async () => {
  savedAre({
    ...MONDAY,
    netType: { id: 'old-type', name: 'Old Type', isRemoved: true },
    bands: [{ id: 'old-band', name: 'Old Band', isRemoved: true }],
    frequencies: [],
  });
  open(EDIT);
  await fill('Net Template name', 'New name');

  press(/Save Net Template/);

  await waitFor(() => {
    expect(sentBody()).toMatchObject({ netType: { id: 'old-type' }, bands: [{ id: 'old-band' }] });
  });
});

/** MONDAY after an Admin renamed the default entries "Weekly" and "2m". */
const RENAMED = madeUpNetTemplate({
  netType: { id: 'weekly', name: 'Every week', isRemoved: false },
  bands: [
    { id: '2m', name: '2 metres', isRemoved: false },
    { id: '70cm', name: '70cm', isRemoved: false },
  ],
  frequencies: [
    { band: { id: '2m', name: '2 metres', isRemoved: false }, frequency: '146.520 MHz' },
  ],
});

/** What can be chosen after that. */
function choicesAreRenamed() {
  vi.mocked(getBands).mockResolvedValue(
    answer([{ id: '2m', name: '2 metres', isDefault: true }, entry('70cm'), entry('40m')]),
  );
  vi.mocked(getNetTypes).mockResolvedValue(
    answer([{ id: 'weekly', name: 'Every week', isDefault: true }]),
  );
}

const suggested = (name: string) => document.querySelector(`datalist option[value="${name}"]`);

test('A37_AC5_whatIsNotTouchedStaysTheSameEntryIfAnAdminRenamesItMeanwhile', async () => {
  open(EDIT);
  await fill('Net Template name', 'Mine');
  await typeBand('40m');
  savedAre(RENAMED);
  choicesAreRenamed();
  act(() => {
    window.dispatchEvent(new Event('visibilitychange'));
  });
  await waitFor(() => {
    expect(suggested('Every week')).toBeInTheDocument();
    expect(suggested('2 metres')).toBeInTheDocument();
  });

  press(/Save Net Template/);

  await waitFor(() => {
    expect(sentBody()).toMatchObject({
      netType: { id: 'weekly' },
      bands: [{ id: '2m' }, { id: '70cm' }, { id: '40m' }],
      frequencies: [{ band: { id: '2m' } }, { band: { id: '70cm' } }],
    });
  });
});

test('A37_AC5_aRenamedEntryStaysTheSameOneAlsoAfterAConflict', async () => {
  open(EDIT);
  await fill('Net Template name', 'Mine');
  await typeBand('40m');
  vi.mocked(changeNetTemplate).mockRejectedValueOnce(CONFLICT);
  savedAre({ ...RENAMED, name: 'Theirs', version: 8 });
  choicesAreRenamed();
  press(/Save Net Template/);
  await screen.findByText(/Someone else changed this Net Template first/);
  expect(chips()).toEqual(['2m', '70cm', '40m']);

  press(/Save Net Template/);

  await waitFor(() => {
    expect(changeNetTemplate).toHaveBeenCalledTimes(2);
  });
  expect(sentBody()).toMatchObject({
    netType: { id: 'weekly' },
    bands: [{ id: '2m' }, { id: '70cm' }, { id: '40m' }],
  });
});

/** What only the deleted one used can't be chosen any more, so its name is sent. */
test('A37_AC5_aDeletedNetTemplateIsCreatedAnewWithTheSameEntriesIfTheyCanBeChosen', async () => {
  const theirs = { id: 'theirs', name: 'Hill repeater', isRemoved: false };
  savedAre({ ...MONDAY, bands: [...MONDAY.bands, theirs] });
  open(EDIT);
  await fill('Net Template name', 'Mine');
  vi.mocked(changeNetTemplate).mockRejectedValue(NOT_FOUND);
  savedAre();
  choicesAreRenamed();
  press(/Save Net Template/);
  await screen.findByText(/Someone else deleted this Net Template/);
  await waitFor(() => {
    expect(suggested('Every week')).toBeInTheDocument();
  });

  press(/^Create Net Template/);

  await waitFor(() => {
    expect(vi.mocked(createNetTemplate).mock.lastCall?.[0].body).toMatchObject({
      netType: { id: 'weekly' },
      bands: [{ id: '2m' }, { id: '70cm' }, { name: 'Hill repeater' }],
    });
  });
});

test('A34_AC2_whoLeavesWhileItIsSavedIsNotBroughtBack', async () => {
  const saved = Promise.withResolvers<ReturnType<typeof answer<NetTemplateResponse>>>();
  vi.mocked(createNetTemplate).mockReturnValue(saved.promise);
  const router = await openNewAndFill();
  press(/^Create Net Template/);
  await screen.findByRole('button', { name: /Saving…/ });

  await act(() => router.navigate('/groups'));
  await screen.findByRole('dialog', { name: 'Leave without saving?' });
  press('Leave without saving');
  await screen.findByRole('heading', { name: 'My Groups' });
  await act(async () => {
    saved.resolve(answer(madeUpNetTemplate()));
    // Until everything that follows the answer is done.
    await new Promise((resolve) => setTimeout(resolve, 50));
  });

  expect(router.state.location.pathname).toBe('/groups');
});

test('A34_AC2_nothingCanBeChangedWhileItIsSaved', async () => {
  const saved = Promise.withResolvers<ReturnType<typeof answer<NetTemplateResponse>>>();
  vi.mocked(changeNetTemplate).mockReturnValue(saved.promise);
  open(EDIT);
  await fill('Net Template name', 'Mine');
  press(/Save Net Template/);
  await waitFor(() => {
    expect(changeNetTemplate).toHaveBeenCalled();
  });

  press('Remove 2m');
  press('Group name {group}');
  press('Create New Roll Call');

  expect(chips()).toEqual(['2m', '70cm']);
  expect(valueOf('Default net name')).toBe('{group} on {date}');
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(screen.getByLabelText('Net Bands (optional)')).toHaveAttribute('readonly');
  saved.resolve(answer(madeUpNetTemplate({ name: 'Mine', version: 4 })));
  await screen.findByText('The Net Template “Mine” is saved.');
});
