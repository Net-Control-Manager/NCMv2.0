import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  addGroupFrequency,
  changeGroupFrequency,
  changeGroupInformation,
  changeGroupLogo,
  getBands,
  getGroup,
  getGroupTypes,
  type GroupFrequencyResponse,
  type GroupResponse,
  removeGroupFrequency,
  removeGroupLogo,
  reorderGroupFrequencies,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { GROUP_ID, madeUpGroup } from '../../../testing/madeUpGroup';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { openGroupPage } from '../openGroupPage';

vi.mock('../../../api');

const PAGE = `/groups/${GROUP_ID}`;
const CONFLICT = { code: 'CONFLICT', detail: 'Someone else changed this first. Load it again.' };
const GONE = { code: 'NOT_FOUND', detail: "This frequency doesn't exist any more." };
const LOGO = new File(['made up'], 'logo.png', { type: 'image/png' });

const frequency = (
  id: string,
  changes: Partial<GroupFrequencyResponse> = {},
): GroupFrequencyResponse => ({
  id,
  bandId: '2m',
  bandName: '2 m',
  isBandRemoved: false,
  frequency: `${id} MHz`,
  version: 0,
  ...changes,
});
const THREE = [frequency('first'), frequency('second', { version: 4 }), frequency('third')];

/** What NCM has saved from now on. The page sees it when it loads the Group again. */
function savedIs(changes: Partial<GroupResponse>) {
  vi.mocked(getGroup).mockResolvedValue(answer(madeUpGroup(changes)));
}

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('USER');
  savedIs({});
  vi.mocked(getGroupTypes).mockResolvedValue(
    answer([{ id: 'club', name: 'Club', isDefault: true }]),
  );
  vi.mocked(getBands).mockResolvedValue(
    answer([
      { id: '2m', name: '2 m', isDefault: true },
      { id: '70cm', name: '70 cm', isDefault: true },
    ]),
  );
});

const rows = () => within(screen.getByRole('list', { name: 'Group frequencies' }));
const valueOf = (label: string) => screen.getByLabelText<HTMLInputElement>(label).value;

/** Another manager saves, and the page loads the Group again by itself. Give it a new name. */
async function othersSave(changes: Partial<GroupResponse> & { name: string }) {
  savedIs(changes);
  act(() => {
    window.dispatchEvent(new Event('visibilitychange'));
  });
  await screen.findByRole('heading', { level: 1, name: changes.name, hidden: true });
}

async function chooseLogo() {
  fireEvent.change(await screen.findByLabelText('New logo'), { target: { files: [LOGO] } });
}

async function openWith(frequencies: GroupFrequencyResponse[]) {
  savedIs({ frequencies });
  const router = openGroupPage(PAGE);
  await screen.findByRole('region', { name: 'Group Information' });
  await screen.findAllByText(/MHz/);
  return router;
}

test('A33_AC2_allInformationIsShownAndSavedWithItsVersion', async () => {
  openGroupPage(PAGE);
  await screen.findByLabelText('Group name');
  expect(valueOf('Website (optional)')).toBe('https://example.org');
  expect(valueOf('Description (optional)')).toBe('We meet on Mondays.');
  const changed = madeUpGroup({ name: 'New name', groupType: 'Own type', version: 4 });
  vi.mocked(changeGroupInformation).mockResolvedValue(answer(changed));
  vi.mocked(getGroup).mockResolvedValue(answer(changed));

  await fill('Group name', 'New name');
  await fill('Group Type', 'Own type');
  press(/Save information/);

  expect(await screen.findByText('The information is saved.')).toBeInTheDocument();
  expect(changeGroupInformation).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID },
    body: {
      name: 'New name',
      groupType: { name: 'Own type' },
      callsign: 'W1TST',
      website: 'https://example.org',
      description: 'We meet on Mondays.',
      version: 3,
    },
  });
  expect(screen.getByRole('heading', { level: 1, name: 'New name' })).toBeInTheDocument();

  await fill('Group name', 'Newer name');
  expect(screen.queryByText('The information is saved.')).not.toBeInTheDocument();
  press(/Save information/);
  await waitFor(() => {
    expect(vi.mocked(changeGroupInformation).mock.lastCall?.[0].body.version).toBe(4);
  });
});

/** An Admin renames the only default Group Type and Band, and the page loads everything again. */
async function adminRenames(frequencies: GroupFrequencyResponse[] = []) {
  savedIs({ groupType: 'Society', frequencies });
  vi.mocked(getGroupTypes).mockResolvedValue(
    answer([{ id: 'club', name: 'Society', isDefault: true }]),
  );
  vi.mocked(getBands).mockResolvedValue(answer([{ id: '2m', name: '2 metres', isDefault: true }]));
  act(() => {
    window.dispatchEvent(new Event('visibilitychange'));
  });
  await waitFor(() => {
    expect(document.querySelector('option[value="Society"]')).toBeInTheDocument();
  });
}

test('A37_AC5_anUntouchedGroupTypeStaysTheSameOneIfAnAdminRenamesItMeanwhile', async () => {
  openGroupPage(PAGE);
  await fill('Group name', 'Mine');
  await adminRenames();
  const saved = madeUpGroup({ name: 'Mine', groupType: 'Society', version: 4 });
  vi.mocked(changeGroupInformation).mockResolvedValue(answer(saved));
  vi.mocked(getGroup).mockResolvedValue(answer(saved));

  press(/Save information/);

  expect(await screen.findByText('The information is saved.')).toBeInTheDocument();
  expect(vi.mocked(changeGroupInformation).mock.lastCall?.[0].body.groupType).toEqual({
    id: 'club',
  });
  expect(valueOf('Group Type')).toBe('Society');
});

test('A37_AC5_aChosenGroupTypeIsSentWithItsIdAndATypedOneWithItsName', async () => {
  vi.mocked(getGroupTypes).mockResolvedValue(
    answer([
      { id: 'club', name: 'Club', isDefault: true },
      { id: 'scouts', name: 'Scouts', isDefault: true },
    ]),
  );
  vi.mocked(changeGroupInformation).mockRejectedValue({ code: 'ANY', detail: 'Not now.' });
  openGroupPage(PAGE);
  await screen.findByLabelText('Group Type');
  await waitFor(() => {
    expect(document.querySelector('option[value="Scouts"]')).toBeInTheDocument();
  });
  await fill('Group Type', 'scouts');
  press(/Save information/);
  await screen.findByText('Not now.');
  expect(vi.mocked(changeGroupInformation).mock.lastCall?.[0].body.groupType).toEqual({
    id: 'scouts',
  });

  await fill('Group Type', 'Typed');
  press(/Save information/);
  await waitFor(() => {
    expect(vi.mocked(changeGroupInformation).mock.lastCall?.[0].body.groupType).toEqual({
      name: 'Typed',
    });
  });
});

test('A37_AC5_theBandOfAFrequencyStaysTheSameOneIfAnAdminRenamesItMeanwhile', async () => {
  await openWith([frequency('first')]);
  press(/^Edit first/);
  await fill('Frequency', '146.550 MHz');
  await adminRenames([frequency('first', { bandName: '2 metres' })]);
  expect(await screen.findByRole('option', { name: '2 metres' })).toBeInTheDocument();

  press(/Save frequency/);

  await waitFor(() => {
    expect(vi.mocked(changeGroupFrequency).mock.lastCall?.[0].body).toMatchObject({
      bandId: '2m',
      frequency: '146.550 MHz',
    });
  });
});

test('A33_AC2_websiteAndDescriptionCanBeRemoved', async () => {
  vi.mocked(changeGroupInformation).mockResolvedValue(
    answer(madeUpGroup({ website: undefined, description: undefined, version: 4 })),
  );
  openGroupPage(PAGE);
  await fill('Website (optional)', '');
  fireEvent.change(screen.getByLabelText('Description (optional)'), { target: { value: '' } });
  press(/Save information/);

  await waitFor(() => {
    expect(changeGroupInformation).toHaveBeenCalledOnce();
  });
  expect(vi.mocked(changeGroupInformation).mock.lastCall?.[0].body).toMatchObject({
    website: '',
    description: '',
  });
});

test.each(['example.org', 'ftp://example.org', 'javascript:alert(1)'])(
  'A33_AC2_theWebsite"%s"IsRefused',
  async (website) => {
    openGroupPage(PAGE);
    await fill('Website (optional)', website);
    press(/Save information/);

    expect(await screen.findByText(/Enter the whole address/)).toBeInTheDocument();
    expect(changeGroupInformation).not.toHaveBeenCalled();
  },
);

test('A33_AC2_theInformationCannotBeChangedWhileItIsSaved', async () => {
  const saved = Promise.withResolvers<ReturnType<typeof answer<GroupResponse>>>();
  vi.mocked(changeGroupInformation).mockReturnValue(saved.promise);
  openGroupPage(PAGE);
  await fill('Group name', 'First');
  press(/Save information/);
  await waitFor(() => {
    expect(changeGroupInformation).toHaveBeenCalledOnce();
  });
  expect(screen.getByLabelText('Group name')).toHaveAttribute('readonly');
  expect(screen.getByLabelText('Description (optional)')).toHaveAttribute('readonly');

  savedIs({ name: 'First', version: 4 });
  saved.resolve(answer(madeUpGroup({ name: 'First', version: 4 })));

  await screen.findByText('The information is saved.');
  expect(screen.getByLabelText('Group name')).not.toHaveAttribute('readonly');
  expect(valueOf('Group name')).toBe('First');
});

test('A33_AC2_afterSavingTheOldInformationDoesNotComeBackForAMoment', async () => {
  vi.mocked(changeGroupInformation).mockResolvedValue(
    answer(madeUpGroup({ name: 'First', version: 4 })),
  );
  openGroupPage(PAGE);
  await fill('Group name', 'First');
  savedIs({ name: 'First', version: 4 });
  const shownNames = vi.spyOn(
    screen.getByLabelText<HTMLInputElement>('Group name'),
    'value',
    'set',
  );

  press(/Save information/);

  await screen.findByText('The information is saved.');
  await act(() => new Promise((resolve) => setTimeout(resolve)));
  expect(shownNames).toHaveBeenCalledWith('First');
  expect(shownNames).not.toHaveBeenCalledWith('Example Radio Club');
});

test('A33_AC2_unchangedInformationStaysReadOnlyUntilItIsSavedToo', async () => {
  const loaded = Promise.withResolvers<ReturnType<typeof answer<GroupResponse>>>();
  const changed = answer(madeUpGroup({ version: 4 }));
  vi.mocked(changeGroupInformation).mockResolvedValue(changed);
  openGroupPage(PAGE);
  await screen.findByLabelText('Group name');
  vi.mocked(getGroup).mockReturnValue(loaded.promise);
  vi.mocked(getGroup).mockClear();

  press(/Save information/);
  // The answer to saving is there, but the Group is still being loaded again.
  await waitFor(() => {
    expect(getGroup).toHaveBeenCalled();
  });
  await act(() => Promise.resolve());
  expect(screen.getByLabelText('Group name')).toHaveAttribute('readonly');

  loaded.resolve(changed);
  await screen.findByText('The information is saved.');
  expect(screen.getByLabelText('Group name')).not.toHaveAttribute('readonly');
});

test('A33_AC6_aConflictKeepsWhatWasTypedAndSaysWhatWouldBeReplaced', async () => {
  vi.mocked(changeGroupInformation).mockRejectedValueOnce(CONFLICT);
  openGroupPage(PAGE);
  await fill('Group name', 'Mine');
  savedIs({ name: 'Theirs', callsign: 'W1NEW', version: 4 });

  press(/Save information/);

  expect(await screen.findByText(/Someone else changed the Group first/)).toBeInTheDocument();
  expect(screen.getByText('Theirs', { selector: 'span' }).closest('li')).toHaveTextContent(
    'Group name: Theirs',
  );
  expect(valueOf('Group name')).toBe('Mine');
  // Not touched here, so it isn't set back to the old value by saving.
  expect(valueOf('Callsign')).toBe('W1NEW');
  expect(screen.queryByText('W1NEW', { selector: 'span' })).not.toBeInTheDocument();

  const saved = madeUpGroup({ name: 'Mine', callsign: 'W1NEW', version: 5 });
  vi.mocked(changeGroupInformation).mockResolvedValue(answer(saved));
  vi.mocked(getGroup).mockResolvedValue(answer(saved));
  press(/Save information/);

  expect(await screen.findByText('The information is saved.')).toBeInTheDocument();
  expect(vi.mocked(changeGroupInformation).mock.lastCall?.[0].body).toMatchObject({
    name: 'Mine',
    callsign: 'W1NEW',
    version: 4,
  });
  expect(screen.queryByText(/Someone else/)).not.toBeInTheDocument();
});

test('A33_AC6_twoManagersWhoTypeTheSameHaveNoConflict', async () => {
  vi.mocked(changeGroupInformation).mockRejectedValueOnce(CONFLICT);
  openGroupPage(PAGE);
  await fill('Group name', 'Same');
  savedIs({ name: 'Same', version: 4 });

  press(/Save information/);

  expect(await screen.findByText('The information is saved.')).toBeInTheDocument();
  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
});

test('A33_AC6_afterAConflictTheOwnChangesCanBeDiscarded', async () => {
  vi.mocked(changeGroupInformation).mockRejectedValueOnce(CONFLICT);
  openGroupPage(PAGE);
  await fill('Group name', 'Mine');
  savedIs({ name: 'Theirs', version: 4 });
  press(/Save information/);
  await screen.findByText(/Someone else changed the Group first/);

  press('Discard my changes');

  expect(valueOf('Group name')).toBe('Theirs');
  expect(screen.queryByText(/Another manager/)).not.toBeInTheDocument();
  await waitFor(() => {
    expect(screen.getByLabelText('Group name')).toHaveFocus();
  });
});

test('A33_AC6_afterAConflictNothingCanBeDiscardedWhileItIsSavedAgain', async () => {
  const saved = Promise.withResolvers<ReturnType<typeof answer<GroupResponse>>>();
  vi.mocked(changeGroupInformation).mockRejectedValueOnce(CONFLICT).mockReturnValue(saved.promise);
  openGroupPage(PAGE);
  await fill('Group name', 'Mine');
  savedIs({ name: 'Theirs', version: 4 });
  press(/Save information/);
  await screen.findByText(/Someone else changed the Group first/);
  press(/Save information/);
  await waitFor(() => {
    expect(changeGroupInformation).toHaveBeenCalledTimes(2);
  });

  press('Discard my changes');

  expect(valueOf('Group name')).toBe('Mine');
  savedIs({ name: 'Mine', version: 5 });
  saved.resolve(answer(madeUpGroup({ name: 'Mine', version: 5 })));
  await screen.findByText('The information is saved.');
});

test('A33_AC6_whatOthersSaveShowsUpOnlyWhileNothingIsTyped', async () => {
  openGroupPage(PAGE);
  await screen.findByLabelText('Group name');
  savedIs({ name: 'Theirs', version: 4 });
  act(() => {
    window.dispatchEvent(new Event('visibilitychange'));
  });
  await waitFor(() => {
    expect(valueOf('Group name')).toBe('Theirs');
  });

  await fill('Group name', 'Mine');
  savedIs({ name: 'Theirs again', version: 5 });
  act(() => {
    window.dispatchEvent(new Event('visibilitychange'));
  });
  await screen.findByRole('heading', { level: 1, name: 'Theirs again' });
  expect(valueOf('Group name')).toBe('Mine');

  vi.mocked(changeGroupInformation).mockRejectedValue(CONFLICT);
  press(/Save information/);
  await waitFor(() => {
    expect(changeGroupInformation).toHaveBeenCalledOnce();
  });
  // The version that the typing is based on, so NCM can refuse it.
  expect(vi.mocked(changeGroupInformation).mock.lastCall?.[0].body.version).toBe(4);
});

test('A33_AC2_aLogoIsReplacedOnlyIfItIsStillTheOneShown', async () => {
  savedIs({ logoVersion: 'old' });
  vi.mocked(changeGroupLogo).mockRejectedValueOnce(CONFLICT);
  openGroupPage(PAGE);
  await chooseLogo();
  savedIs({ logoVersion: 'theirs' });
  press(/Save logo/);
  expect(await screen.findByText(/Someone else changed the logo first/)).toBeInTheDocument();
  expect(document.querySelector('img')).toHaveAttribute(
    'src',
    `/api/v1/groups/${GROUP_ID}/logo?version=theirs`,
  );

  vi.mocked(changeGroupLogo).mockResolvedValue(answer(undefined));
  savedIs({ logoVersion: 'mine' });
  press(/Save logo/);

  expect(await screen.findByText('The new logo is saved.')).toBeInTheDocument();
  expect(vi.mocked(changeGroupLogo).mock.calls.map(([options]) => options)).toEqual(
    ['old', 'theirs'].map((version) => ({
      path: { groupId: GROUP_ID },
      query: { version },
      body: LOGO,
    })),
  );
  expect(screen.queryByRole('button', { name: "Don't use this file" })).not.toBeInTheDocument();
});

test('A33_AC6_aLogoThatCameAfterTheFileWasChosenIsNotReplacedWithoutAWord', async () => {
  savedIs({ logoVersion: 'old' });
  openGroupPage(PAGE);
  await chooseLogo();
  await othersSave({ name: 'Newer', logoVersion: 'theirs' });
  vi.mocked(changeGroupLogo).mockRejectedValueOnce(CONFLICT).mockResolvedValue(answer(undefined));

  press(/Save logo/);
  await screen.findByText(/Someone else changed the logo first/);
  // Not the one that came after the message either.
  await othersSave({ name: 'Newest', logoVersion: 'newest' });
  press(/Save logo/);

  await screen.findByText('The new logo is saved.');
  expect(vi.mocked(changeGroupLogo).mock.calls.map(([{ query }]) => query?.version)).toEqual([
    'old',
    'theirs',
  ]);
});

test('A33_AC6_theFirstLogoDoesNotReplaceOneThatSomeoneElseUploadedMeanwhile', async () => {
  openGroupPage(PAGE);
  await chooseLogo();
  await othersSave({ name: 'Newer', logoVersion: 'theirs' });
  vi.mocked(changeGroupLogo).mockRejectedValue(CONFLICT);

  press(/Save logo/);

  await screen.findByText(/Someone else changed the logo first/);
  expect(vi.mocked(changeGroupLogo).mock.lastCall?.[0].query).toBeUndefined();
});

test('A33_AC2_aFileThatIsChosenAgainReplacesTheLogoThatIsShownThen', async () => {
  savedIs({ logoVersion: 'old' });
  vi.mocked(changeGroupLogo).mockResolvedValue(answer(undefined));
  openGroupPage(PAGE);
  await chooseLogo();
  await othersSave({ name: 'Newer', logoVersion: 'theirs' });
  press("Don't use this file");
  await chooseLogo();

  press(/Save logo/);

  await screen.findByText('The new logo is saved.');
  expect(vi.mocked(changeGroupLogo).mock.lastCall?.[0].query?.version).toBe('theirs');
});

test('A33_AC6_aLogoThatCameWhileThePageAskedIsNotRemoved', async () => {
  savedIs({ logoVersion: 'old' });
  vi.mocked(removeGroupLogo).mockRejectedValue(CONFLICT);
  openGroupPage(PAGE);
  await screen.findByLabelText('New logo');
  press('Remove logo');
  await othersSave({ name: 'Newer', logoVersion: 'theirs' });

  press('Remove logo');

  expect(await screen.findByText(/It was not removed/)).toBeInTheDocument();
  expect(vi.mocked(removeGroupLogo).mock.lastCall?.[0].query.version).toBe('old');
});

test('A33_AC2_theLogoIsRemovedAfterAQuestionAndTheFocusGoesToTheMessage', async () => {
  savedIs({ logoVersion: 'old' });
  vi.mocked(removeGroupLogo).mockResolvedValue(answer(undefined));
  openGroupPage(PAGE);
  await screen.findByLabelText('New logo');
  press('Remove logo');
  press('Cancel');
  expect(removeGroupLogo).not.toHaveBeenCalled();

  savedIs({});
  press('Remove logo');
  press('Remove logo');

  const message = await screen.findByText('The logo is removed.');
  expect(removeGroupLogo).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID },
    query: { version: 'old' },
  });
  expect(screen.getByText('The Group has no logo.')).toBeInTheDocument();
  await waitFor(() => {
    expect(message.parentElement).toHaveFocus();
  });
});

test('A33_AC3_aFrequencyIsAddedInTheList', async () => {
  await openWith([]);
  vi.mocked(addGroupFrequency).mockResolvedValue(answer(frequency('146.520')));
  press(/Add Frequency/);
  await waitFor(() => {
    expect(screen.getByLabelText('Band')).toHaveFocus();
  });
  press(/Save frequency/);
  expect(await screen.findByText('Choose a Band.')).toBeInTheDocument();
  expect(screen.getByText('Enter a frequency.')).toBeInTheDocument();
  expect(addGroupFrequency).not.toHaveBeenCalled();

  fireEvent.change(screen.getByLabelText('Band'), { target: { value: '2m' } });
  await fill('Frequency', '146.520 MHz');
  savedIs({ frequencies: [frequency('146.520')] });
  press(/Save frequency/);

  expect(await screen.findByText('The frequency is saved.')).toBeInTheDocument();
  expect(rows().getByText('146.520 MHz')).toBeInTheDocument();
  expect(addGroupFrequency).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID },
    body: { bandId: '2m', frequency: '146.520 MHz', backupFrequency: undefined },
  });
  expect(screen.getByRole('button', { name: 'Add Frequency' })).toHaveFocus();
});

test('A33_AC3_aFrequencyIsChangedInItsRowAlsoWithABandOfAnotherManager', async () => {
  const theirs = frequency('first', { bandId: 'own', bandName: 'Their Band', version: 7 });
  await openWith([theirs, frequency('second')]);
  vi.mocked(changeGroupFrequency).mockResolvedValue(answer(theirs));

  press('Edit first MHz (Their Band)');

  const band = await rows().findByLabelText('Band');
  expect(band).toHaveValue('own');
  expect(screen.getByRole('button', { name: 'Edit second MHz (2 m)' })).toBeDisabled();
  expect(screen.getByText('Save or cancel the open frequency first.')).toBeInTheDocument();
  await fill('Backup (optional)', '146.550');
  press(/Save frequency/);

  await screen.findByText('The frequency is saved.');
  expect(changeGroupFrequency).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID, frequencyId: 'first' },
    body: { bandId: 'own', frequency: 'first MHz', backupFrequency: '146.550', version: 7 },
  });
  expect(screen.getByRole('button', { name: 'Edit first MHz (Their Band)' })).toHaveFocus();
});

test('A37_AC5_aRemovedBandCanStayButIsNotOfferedForAnotherFrequency', async () => {
  const removed = frequency('first', { bandId: 'old', bandName: 'Old Band', isBandRemoved: true });
  await openWith([removed, frequency('second')]);

  press('Edit first MHz (Old Band)');
  expect(await rows().findByLabelText('Band')).toHaveValue('old');
  press('Cancel');

  press('Edit second MHz (2 m)');
  expect(await rows().findByLabelText('Band')).toHaveValue('2m');
  expect(screen.queryByRole('option', { name: 'Old Band' })).not.toBeInTheDocument();
});

test('A33_AC3_aFrequencyCannotBeChangedWhileItIsSaved', async () => {
  const saved = Promise.withResolvers<ReturnType<typeof answer<GroupFrequencyResponse>>>();
  await openWith(THREE);
  vi.mocked(changeGroupFrequency).mockReturnValue(saved.promise);
  press('Edit second MHz (2 m)');
  await fill('Frequency', 'mine');
  press(/Save frequency/);
  await waitFor(() => {
    expect(changeGroupFrequency).toHaveBeenCalledOnce();
  });

  expect(screen.getByLabelText('Frequency')).toHaveAttribute('readonly');
  expect(screen.getByRole('option', { name: '70 cm' })).toBeDisabled();

  saved.resolve(answer(frequency('second')));
  await screen.findByText('The frequency is saved.');
});

test('A33_AC6_aConflictInARowKeepsWhatWasTypedAndShowsWhatIsSaved', async () => {
  await openWith(THREE);
  press('Edit second MHz (2 m)');
  await fill('Frequency', 'mine');
  vi.mocked(changeGroupFrequency).mockRejectedValueOnce(CONFLICT);
  savedIs({ frequencies: [frequency('second', { frequency: 'theirs', version: 5 })] });

  press(/Save frequency/);

  expect(await screen.findByRole('alert')).toHaveTextContent(
    'Saved now: theirs (2 m), no backup. Save again to replace it with yours.',
  );
  expect(valueOf('Frequency')).toBe('mine');
  vi.mocked(changeGroupFrequency).mockResolvedValue(answer(frequency('second')));
  press(/Save frequency/);
  await screen.findByText('The frequency is saved.');
  expect(vi.mocked(changeGroupFrequency).mock.calls.map(([{ body }]) => body.version)).toEqual([
    4, 5,
  ]);
});

test('A33_AC6_aRowThatSomeoneRemovedKeepsWhatWasTypedAndCanBeAddedAgain', async () => {
  await openWith(THREE);
  press('Edit second MHz (2 m)');
  await fill('Frequency', 'mine');
  vi.mocked(changeGroupFrequency).mockRejectedValue(GONE);
  savedIs({ frequencies: [frequency('first')] });

  press(/Save frequency/);

  expect(await screen.findByText(/Someone else removed this frequency/)).toBeInTheDocument();
  expect(valueOf('Frequency')).toBe('mine');
  vi.mocked(addGroupFrequency).mockResolvedValue(answer(frequency('new')));
  press(/Save frequency/);
  await screen.findByText('The frequency is saved.');
  expect(vi.mocked(addGroupFrequency).mock.lastCall?.[0].body.frequency).toBe('mine');
});

test('A33_AC3_aFrequencyIsRemovedAfterAQuestionInItsRow', async () => {
  await openWith(THREE);
  vi.mocked(removeGroupFrequency).mockResolvedValue(answer(undefined));
  press('Remove second MHz (2 m)');
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Keep second MHz (2 m)' })).toHaveFocus();
  press('Keep second MHz (2 m)');
  expect(removeGroupFrequency).not.toHaveBeenCalled();
  expect(screen.getByRole('button', { name: 'Edit second MHz (2 m)' })).toHaveFocus();

  press('Remove second MHz (2 m)');
  savedIs({ frequencies: [frequency('first'), frequency('third')] });
  press('Yes, remove second MHz (2 m)');

  const message = await screen.findByText('second MHz (2 m) is removed.');
  expect(removeGroupFrequency).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID, frequencyId: 'second' },
    query: { version: 4 },
  });
  expect(rows().getAllByRole('listitem')).toHaveLength(2);
  await waitFor(() => {
    expect(message.parentElement).toHaveFocus();
  });
});

test('A33_AC6_aFrequencyThatSomeoneChangedIsNotRemoved', async () => {
  await openWith(THREE);
  vi.mocked(removeGroupFrequency).mockRejectedValue(CONFLICT);
  savedIs({ frequencies: [frequency('second', { frequency: 'theirs', version: 5 })] });
  press('Remove second MHz (2 m)');
  press('Yes, remove second MHz (2 m)');

  expect(await screen.findByRole('alert')).toHaveTextContent('It was not removed.');
  expect(rows().getByText('theirs')).toBeInTheDocument();
});

test('A33_AC6_aFrequencyThatChangedWhileTheRowAskedIsNotRemoved', async () => {
  await openWith(THREE);
  vi.mocked(removeGroupFrequency).mockRejectedValue(CONFLICT);
  press('Remove second MHz (2 m)');
  await othersSave({
    name: 'Newer',
    frequencies: [frequency('second', { frequency: 'theirs', version: 5 })],
  });

  press('Yes, remove theirs (2 m)');

  expect(await screen.findByRole('alert')).toHaveTextContent('It was not removed.');
  expect(vi.mocked(removeGroupFrequency).mock.lastCall?.[0].query.version).toBe(4);
});

test('A33_AC3_theOrderIsChangedByButtonsAndSentOnce', async () => {
  await openWith(THREE);
  vi.mocked(reorderGroupFrequencies).mockResolvedValue(answer([]));
  press('Change the order');
  const up = screen.getByRole('button', { name: 'Move up: third MHz (2 m)' });
  up.focus();

  press('Move up: third MHz (2 m)');
  expect(screen.getByText(/Now at place 2 of 3/)).toBeInTheDocument();
  expect(up).toHaveFocus();
  press('Move up: third MHz (2 m)');
  // At the top it does nothing more, but keeps the focus.
  press('Move up: third MHz (2 m)');
  expect(up).toHaveFocus();
  expect(reorderGroupFrequencies).not.toHaveBeenCalled();
  press('Move down: first MHz (2 m)');
  press('Save order');

  expect(await screen.findByText('The new order is saved.')).toBeInTheDocument();
  expect(reorderGroupFrequencies).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID },
    body: {
      frequencies: [
        { id: 'third', version: 0 },
        { id: 'second', version: 4 },
        { id: 'first', version: 0 },
      ],
    },
  });
  expect(screen.getByRole('button', { name: 'Change the order' })).toHaveFocus();
});

test('A33_AC6_afterAConflictTheChosenOrderStaysAndCanBeSavedAgain', async () => {
  await openWith(THREE);
  press('Change the order');
  press('Move up: third MHz (2 m)');
  press('Move up: third MHz (2 m)');
  vi.mocked(reorderGroupFrequencies).mockRejectedValueOnce(CONFLICT);
  savedIs({
    frequencies: [frequency('new'), frequency('first', { version: 2 }), frequency('third')],
  });

  press('Save order');

  expect(await screen.findByRole('alert')).toHaveTextContent('Your order is kept.');
  vi.mocked(reorderGroupFrequencies).mockResolvedValue(answer([]));
  press('Save order');
  await screen.findByText('The new order is saved.');
  expect(vi.mocked(reorderGroupFrequencies).mock.lastCall?.[0].body.frequencies).toEqual([
    { id: 'third', version: 0 },
    { id: 'first', version: 2 },
    { id: 'new', version: 0 },
  ]);
});

test('A33_AC1_unsavedChangesStayInTheirSectionAndLeavingAsksFirst', async () => {
  const router = openGroupPage(PAGE);
  await fill('Group name', 'Mine');

  fireEvent.click(screen.getByRole('link', { name: 'POIs' }));
  expect(await screen.findByRole('region', { name: 'POIs' })).toBeInTheDocument();
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  await act(() => router.navigate(-1));
  expect(valueOf('Group name')).toBe('Mine');

  await act(() => router.navigate(-1));
  expect(await screen.findByRole('dialog', { name: 'Leave without saving?' })).toBeInTheDocument();
  press('Keep editing');
  expect(valueOf('Group name')).toBe('Mine');
  expect(router.state.location.pathname).toBe(PAGE);

  await act(() => router.navigate(-1));
  press('Leave without saving');
  expect(await screen.findByRole('heading', { name: 'My Groups' })).toBeInTheDocument();
});

test.each([
  ['aNewFrequency', () => fill('Frequency', 'mine'), /Add Frequency/],
  [
    'aNewOrder',
    () => {
      press('Move down: first MHz (2 m)');
    },
    'Change the order',
  ],
  [
    'aChosenLogo',
    () => {
      fireEvent.change(screen.getByLabelText('New logo'), { target: { files: [LOGO] } });
    },
    undefined,
  ],
])('A33_AC1_leavingAsksAlsoFor%s', async (_, change, button) => {
  const router = await openWith(THREE);
  if (button) press(button);
  await act(async () => {
    await change();
  });

  await act(() => router.navigate('/groups'));

  expect(await screen.findByRole('dialog', { name: 'Leave without saving?' })).toBeInTheDocument();
});

test('A33_AC1_withoutChangesNobodyIsAsked', async () => {
  const router = await openWith(THREE);

  await act(() => router.navigate('/groups'));

  expect(await screen.findByRole('heading', { name: 'My Groups' })).toBeInTheDocument();
});
