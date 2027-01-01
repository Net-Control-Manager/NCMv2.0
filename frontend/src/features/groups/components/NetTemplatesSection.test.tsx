import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  changeRollCall,
  createRollCall,
  deleteNetTemplate,
  deleteRollCall,
  getGroup,
  getNetTemplates,
  getRollCalls,
  type RollCallResponse,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { GROUP_ID, madeUpGroup } from '../../../testing/madeUpGroup';
import { madeUpNetTemplate, madeUpRollCall } from '../../../testing/madeUpNetTemplate';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { openGroupPage } from '../openGroupPage';

vi.mock('../../../api');

const PAGE = `/groups/${GROUP_ID}/templates`;
const MONDAY = madeUpNetTemplate();
const TEMPLATE_OF_OTHERS = madeUpNetTemplate({
  id: 'weather',
  name: 'Weather Net',
  netType: { id: 'weather', name: 'Weather', isRemoved: false },
  bands: [],
  frequencies: [],
  rollCallId: undefined,
});
const OFFICERS = madeUpRollCall();
const CONFLICT = { code: 'CONFLICT', detail: 'Someone else changed this first. Load it again.' };

const tableOf = (label: string) => screen.findByRole('table', { name: label });
const textsOf = (table: HTMLElement) =>
  within(table)
    .getAllByRole('row')
    .slice(1)
    .map((row) =>
      within(row)
        .getAllByRole('cell')
        .slice(0, -1)
        .map((cell) => cell.lastChild?.textContent),
    );

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('USER');
  vi.mocked(getGroup).mockResolvedValue(answer(madeUpGroup()));
  vi.mocked(getNetTemplates).mockResolvedValue(answer([MONDAY, TEMPLATE_OF_OTHERS]));
  vi.mocked(getRollCalls).mockResolvedValue(answer([OFFICERS]));
});

test('A34_AC1_theSectionListsNetTemplatesAndRollCallsInTwoTables', async () => {
  openGroupPage(PAGE);

  const netTemplates = await tableOf('Net Templates');
  await waitFor(() => {
    expect(textsOf(netTemplates)).toEqual([
      ['Monday Net', 'Weekly', '2m, 70cm', '146.520 MHz (2m)', 'Officers'],
      ['Weather Net', 'Weather', 'None', 'None', 'None'],
    ]);
  });
  expect(textsOf(await tableOf('Roll Calls'))).toEqual([['Officers', '2']]);
});

test('A34_AC1_theButtonForARollCallStandsLeftOfTheOneForANetTemplate', async () => {
  openGroupPage(PAGE);

  const rollCall = await screen.findByRole('button', { name: 'Create New Roll Call' });
  const netTemplate = screen.getByRole('link', { name: 'Create New Net Template' });

  expect(rollCall.nextElementSibling).toBe(netTemplate);
  expect(netTemplate).toHaveAttribute('href', `${PAGE}/new`);
});

test('A34_AC1_nameAndPencilOpenTheNetTemplate', async () => {
  openGroupPage(PAGE);

  expect(await screen.findByRole('link', { name: 'Monday Net' })).toHaveAttribute(
    'href',
    `${PAGE}/${MONDAY.id}`,
  );
  expect(screen.getByRole('link', { name: 'Edit Monday Net' })).toHaveAttribute(
    'href',
    `${PAGE}/${MONDAY.id}`,
  );
});

/** Another section, then this one, then the dialog, which has no address. */
async function editOfficersAfterAnotherSection() {
  const router = openGroupPage(`/groups/${GROUP_ID}`);
  fireEvent.click(await screen.findByRole('link', { name: 'Net Templates' }));
  fireEvent.click(await screen.findByRole('button', { name: 'Edit Officers' }));
  await screen.findByRole('dialog', { name: 'Edit Roll Call' });
  return router;
}

async function expectNoDialog() {
  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
}

/** Whether the browser asks before the tab is closed or loaded again. */
const asksBeforeReload = () => !fireEvent(window, new Event('beforeunload', { cancelable: true }));

test('A34_AC2_backClosesOnlyTheDialogOfARollCallAndKeepsTheSection', async () => {
  const router = await editOfficersAfterAnotherSection();
  expect(asksBeforeReload()).toBe(false);

  await act(() => router.navigate(-1));

  await expectNoDialog();
  expect(router.state.location.pathname).toBe(PAGE);
  await act(() => router.navigate(-1));
  expect(router.state.location.pathname).toBe(`/groups/${GROUP_ID}`);
});

test('A34_AC2_backAsksBeforeAChangedRollCallIsLostAndThenClosesOnlyItsDialog', async () => {
  const router = await editOfficersAfterAnotherSection();
  await fill('Roll Call name', 'Typed');
  expect(asksBeforeReload()).toBe(true);

  await act(() => router.navigate(-1));
  await screen.findByRole('dialog', { name: 'Close without saving the Roll Call?' });
  press('Keep editing');
  expect(screen.getByLabelText('Roll Call name')).toHaveValue('Typed');

  await act(() => router.navigate(-1));
  await screen.findByRole('dialog', { name: 'Close without saving the Roll Call?' });
  press('Close without saving');
  await expectNoDialog();
  expect(router.state.location.pathname).toBe(PAGE);
  expect(changeRollCall).not.toHaveBeenCalled();
});

test('A34_AC2_backAsksAboutANewRollCallWhoseDialogWasOpenedByItsAddress', async () => {
  const router = openGroupPage(`${PAGE}?new-roll-call`);
  await fill('Roll Call name', 'Typed');

  await act(() => router.navigate(-1));

  await screen.findByRole('dialog', { name: 'Close without saving the Roll Call?' });
  press('Close without saving');
  expect(await screen.findByRole('heading', { name: 'My Groups' })).toBeInTheDocument();
});

test('A34_AC2_backDoesNothingWhileARollCallIsSaved', async () => {
  const saved = Promise.withResolvers<ReturnType<typeof answer<RollCallResponse>>>();
  vi.mocked(changeRollCall).mockReturnValue(saved.promise);
  const router = await editOfficersAfterAnotherSection();
  await fill('Roll Call name', 'Typed');
  press(/Save Roll Call/);
  await screen.findByRole('button', { name: /Saving…/ });

  await act(() => router.navigate(-1));

  expect(screen.getAllByRole('dialog')).toHaveLength(1);
  expect(router.state.location.pathname).toBe(PAGE);
  saved.reject(new TypeError('Failed to fetch'));
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');
  expect(screen.getAllByRole('dialog')).toHaveLength(1);
  expect(screen.getByLabelText('Roll Call name')).toHaveValue('Typed');
});

test.each(['Officers', 'Edit Officers'])('A34_AC1_"%s"OpensTheRollCall', async (button) => {
  openGroupPage(PAGE);

  fireEvent.click(await screen.findByRole('button', { name: button }));

  const dialog = within(await screen.findByRole('dialog', { name: 'Edit Roll Call' }));
  expect(dialog.getByLabelText('Roll Call name')).toHaveValue('Officers');
  expect(dialog.getByText('N0BBB')).toBeInTheDocument();
});

test('A34_AC1_anEmptyListSaysSoAndOneThatFailsToLoadSaysWhy', async () => {
  vi.mocked(getNetTemplates).mockResolvedValue(answer([]));
  vi.mocked(getRollCalls).mockRejectedValue({ code: 'TOO_MANY_REQUESTS', detail: 'Too fast.' });
  openGroupPage(PAGE);

  expect(await screen.findByText('There are no Net Templates yet.')).toBeInTheDocument();
  expect(await screen.findByRole('alert')).toHaveTextContent('Too fast.');
});

test('A34_AC1_theDialogForANewRollCallHasAnAddressAndSaysWhenItIsSaved', async () => {
  vi.mocked(createRollCall).mockResolvedValue(answer(madeUpRollCall({ name: 'Crew' })));
  const router = openGroupPage(`${PAGE}?new-roll-call`);
  const dialog = await screen.findByRole('dialog', { name: 'Create a Roll Call' });
  await fill('Roll Call name', 'Crew');

  fireEvent.click(within(dialog).getByRole('button', { name: /Create Roll Call/ }));

  expect(await screen.findByText('The Roll Call “Crew” is saved.')).toBeInTheDocument();
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(router.state.location).toMatchObject({ pathname: PAGE, search: '' });
});

test('A34_AC1_aChangedRollCallIsSavedFromTheSection', async () => {
  vi.mocked(changeRollCall).mockResolvedValue(answer(madeUpRollCall({ name: 'Board' })));
  openGroupPage(PAGE);
  fireEvent.click(await screen.findByRole('button', { name: 'Officers' }));
  await fill('Roll Call name', 'Board');

  press(/Save Roll Call/);

  expect(await screen.findByText('The Roll Call “Board” is saved.')).toBeInTheDocument();
  expect(changeRollCall).toHaveBeenCalledWith({
    path: { groupId: GROUP_ID, rollCallId: 'officers' },
    query: { version: 2 },
    body: { name: 'Board', callsigns: ['N0AAA', 'N0BBB'] },
  });
});

test('A34_AC8_aNetTemplateIsDeletedOnlyAfterAQuestion', async () => {
  vi.mocked(deleteNetTemplate).mockResolvedValue(answer(undefined));
  openGroupPage(PAGE);
  fireEvent.click(await screen.findByRole('button', { name: 'Delete Monday Net' }));
  const question = screen.getByRole('dialog', { name: 'Delete this Net Template?' });
  expect(question).toHaveTextContent('“Monday Net”');
  expect(deleteNetTemplate).not.toHaveBeenCalled();
  vi.mocked(getNetTemplates).mockResolvedValue(answer([TEMPLATE_OF_OTHERS]));

  press('Delete Net Template');

  const outcome = await screen.findByText('The Net Template “Monday Net” is deleted.');
  await waitFor(() => {
    expect(outcome.parentElement).toHaveFocus();
  });
  expect(deleteNetTemplate).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID, netTemplateId: MONDAY.id },
    query: { version: 3 },
  });
  expect(screen.queryByRole('link', { name: 'Monday Net' })).not.toBeInTheDocument();
});

test('A34_AC8_theQuestionNamesTheNetTemplatesThatThenHaveNoRollCall', async () => {
  vi.mocked(deleteRollCall).mockResolvedValue(answer(undefined));
  openGroupPage(PAGE);
  await screen.findByRole('link', { name: 'Monday Net' });
  fireEvent.click(await screen.findByRole('button', { name: 'Delete Officers' }));

  const question = screen.getByRole('dialog', { name: 'Delete this Roll Call?' });
  expect(question).toHaveTextContent('Net Templates that use it then have no Roll Call.');
  expect(question).toHaveTextContent('These use it now: “Monday Net”.');

  vi.mocked(getRollCalls).mockResolvedValue(answer([]));
  vi.mocked(getNetTemplates).mockResolvedValue(
    answer([madeUpNetTemplate({ rollCallId: undefined, version: 4 })]),
  );
  press('Delete Roll Call');

  expect(await screen.findByText('The Roll Call “Officers” is deleted.')).toBeInTheDocument();
  expect(textsOf(await tableOf('Net Templates'))[0]).toContain('None');
  expect(screen.getByText('There are no Roll Calls yet.')).toBeInTheDocument();
});

test('A34_AC9_deletingCountsForTheVersionThatTheQuestionWasAskedAbout', async () => {
  vi.mocked(deleteRollCall).mockRejectedValue(CONFLICT);
  openGroupPage(PAGE);
  fireEvent.click(await screen.findByRole('button', { name: 'Delete Officers' }));
  vi.mocked(getRollCalls).mockResolvedValue(answer([madeUpRollCall({ version: 9 })]));
  fireEvent(window, new Event('visibilitychange'));
  await waitFor(() => {
    expect(getRollCalls).toHaveBeenCalledTimes(2);
  });

  press('Delete Roll Call');

  expect(await screen.findByRole('alert')).toHaveTextContent(
    "Another manager changed this Roll Call first, so it isn't deleted.",
  );
  expect(deleteRollCall).toHaveBeenCalledWith(
    expect.objectContaining({ query: { version: OFFICERS.version } }),
  );
});
