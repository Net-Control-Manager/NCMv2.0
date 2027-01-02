import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { type ReactNode, useState } from 'react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  changeGroupLogo,
  createGroup,
  getBands,
  getGroups,
  getGroupTypes,
  type GroupResponse,
  inviteGroupManager,
} from '../api';
import type { CreatedGroup } from '../hooks/useCreateGroup';
import { useDialogAddress } from '../hooks/useDialogAddress';
import { fill, press } from '../testing/form';
import { answer } from '../testing/mockedApi';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { CreateGroupDialog } from './CreateGroupDialog';
import { UnsavedWorkGuard } from './UnsavedWorkGuard';

vi.mock('../api');

const CLUB = {
  id: 'club',
  name: 'Example Radio Club',
  groupType: 'Club',
  groupTypeId: 'club-type',
  callsign: 'W1TST',
};
const LOGO = new File(['made up'], 'logo.png', { type: 'image/png' });
const NOT_CLAIMED = {
  code: 'CALLSIGN_NOT_CLAIMED',
  detail: 'No User has claimed this callsign. Try adding the person by email address.',
};

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(getGroups).mockResolvedValue(answer([]));
  vi.mocked(getGroupTypes).mockResolvedValue(
    answer([
      { id: '1', name: 'My own type', isDefault: false },
      { id: '2', name: 'Club', isDefault: true },
    ]),
  );
  vi.mocked(getBands).mockResolvedValue(answer([{ id: '2m', name: '2 m', isDefault: true }]));
  vi.mocked(createGroup).mockResolvedValue(
    answer({ ...CLUB, frequencies: [], version: 0, isDeleted: false }),
  );
  vi.mocked(changeGroupLogo).mockResolvedValue(answer(undefined));
  vi.mocked(inviteGroupManager).mockResolvedValue(answer(undefined));
});

/** Every page with this dialog has the guard. */
const inGuard = (page: ReactNode) => (
  <UnsavedWorkGuard isSamePage={(path) => path === '/groups'}>{page}</UnsavedWorkGuard>
);

/** A page that opens the dialog without an address, such as a form for a new net. */
function OtherPage({ onCreated }: { onCreated: (group: CreatedGroup) => void }) {
  const [isOpen, setIsOpen] = useState(false);
  return (
    <>
      <button
        onClick={() => {
          setIsOpen(true);
        }}
      >
        New Group
      </button>
      <CreateGroupDialog
        isOpen={isOpen}
        hasAddress={false}
        onCreated={onCreated}
        onClose={() => {
          setIsOpen(false);
        }}
      />
    </>
  );
}

function PageWithAddress() {
  const { isOpen, close } = useDialogAddress('create-group');
  return <CreateGroupDialog isOpen={isOpen} hasAddress onCreated={vi.fn()} onClose={close} />;
}

async function openDialog() {
  const onCreated = vi.fn();
  const router = createMemoryRouter([
    { path: '/', element: inGuard(<OtherPage onCreated={onCreated} />) },
  ]);
  renderWithQueryClient(<RouterProvider router={router} />);
  screen.getByRole('button', { name: 'New Group' }).focus();
  press('New Group');
  await screen.findByRole('dialog', { name: 'Create a Group' });
  return onCreated;
}

async function openDialogByItsAddress() {
  const router = createMemoryRouter(
    [
      { path: '/before', element: <p>Page before</p> },
      { path: '/groups', element: inGuard(<PageWithAddress />) },
    ],
    { initialEntries: ['/before', '/groups?create-group'] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  await screen.findByRole('dialog', { name: 'Create a Group' });
  return router;
}

async function fillInWhatIsRequired() {
  await fill('Group name', CLUB.name);
  await fill('Callsign', CLUB.callsign);
  await fill('Group Type', CLUB.groupType);
}

function chooseLogo(label: string, logo: File) {
  fireEvent.change(screen.getByLabelText(label), { target: { files: [logo] } });
}

async function addManager(contact: string) {
  press('Add Manager');
  const fields = await screen.findAllByLabelText('Callsign or email address');
  fireEvent.change(fields.at(-1) as HTMLElement, { target: { value: contact } });
}

const question = () => screen.findByRole('dialog', { name: 'Close without creating the Group?' });

async function expectClosed() {
  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
}

test('A32_AC3_AC4_theDialogSavesAllInformationAndHandsTheGroupToItsCaller', async () => {
  const onCreated = await openDialog();
  await fillInWhatIsRequired();
  await fill('Website (optional)', 'https://example.org');
  fireEvent.change(screen.getByLabelText('Description (optional)'), {
    target: { value: 'Two lines\nof text' },
  });
  chooseLogo('Logo (optional)', LOGO);
  press('Add Frequency');
  fireEvent.change(await screen.findByLabelText('Band'), { target: { value: '2m' } });
  await fill('Frequency', '146.520 MHz');

  press(/Create Group/);

  await expectClosed();
  expect(createGroup).toHaveBeenCalledExactlyOnceWith({
    body: {
      ...{ name: CLUB.name, groupType: 'Club', callsign: 'W1TST' },
      ...{ website: 'https://example.org', description: 'Two lines\nof text' },
      frequencies: [{ bandId: '2m', frequency: '146.520 MHz', backupFrequency: undefined }],
    },
  });
  expect(changeGroupLogo).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: 'club' },
    body: LOGO,
  });
  expect(onCreated).toHaveBeenCalledExactlyOnceWith(expect.objectContaining(CLUB));
  expect(screen.getByRole('button', { name: 'New Group' })).toHaveFocus();
});

test('A32_AC3_nameTypeAndCallsignAreRequired', async () => {
  await openDialog();

  press(/Create Group/);

  expect(await screen.findByText('Enter the name of the Group.')).toBeInTheDocument();
  expect(screen.getByText('Choose or type what kind of Group it is.')).toBeInTheDocument();
  expect(screen.getByText('Enter the callsign of the Group.')).toBeInTheDocument();
  expect(createGroup).not.toHaveBeenCalled();
});

test.each(['example.org', 'javascript:alert(1)'])(
  'A32_AC3_the website "%s" is refused',
  async (website) => {
    await openDialog();
    await fillInWhatIsRequired();
    await fill('Website (optional)', website);

    press(/Create Group/);

    expect(await screen.findByText(/Enter the whole address/)).toBeInTheDocument();
    expect(createGroup).not.toHaveBeenCalled();
  },
);

test('A32_AC3_anEmptyFrequencyIsLeftOutAndAHalfOneIsRefused', async () => {
  await openDialog();
  await fillInWhatIsRequired();
  press('Add Frequency');
  press('Add Frequency');
  const [first] = screen.getAllByRole('group', { name: /^Frequency \d/ }) as [HTMLElement];
  fireEvent.change(within(first).getByLabelText('Backup (optional)'), {
    target: { value: '147.000' },
  });

  press(/Create Group/);
  expect(await screen.findByText('Choose a Band.')).toBeInTheDocument();
  expect(screen.getByText('Enter a frequency.')).toBeInTheDocument();
  expect(createGroup).not.toHaveBeenCalled();

  press('Remove Frequency 1');
  expect(screen.getByRole('button', { name: 'Add Frequency' })).toHaveFocus();
  press(/Create Group/);
  await expectClosed();
  expect(vi.mocked(createGroup).mock.calls[0]?.[0].body.frequencies).toEqual([]);
});

test('A32_AC3_bandsThatCouldNotBeLoadedCanBeLoadedAgain', async () => {
  vi.mocked(getBands).mockRejectedValueOnce(new Error('offline'));
  await openDialog();

  fireEvent.click(await screen.findByRole('button', { name: 'Load the Bands again' }));
  press('Add Frequency');

  expect(await screen.findByRole('option', { name: '2 m' })).toBeInTheDocument();
});

test('A32_AC5_theTypeOffersTheOwnOnesFirstAndTakesATypedOne', async () => {
  await openDialog();
  await fillInWhatIsRequired();
  const field = screen.getByLabelText('Group Type');
  await waitFor(() => {
    const list = document.getElementById(field.getAttribute('list') ?? '');
    const names = [...(list?.querySelectorAll('option') ?? [])].map(({ value }) => value);
    expect(names).toEqual(['My own type', 'Club']);
  });

  await fill('Group Type', 'Typed just now');
  press(/Create Group/);

  await expectClosed();
  expect(vi.mocked(createGroup).mock.calls[0]?.[0].body.groupType).toBe('Typed just now');
});

test('A32_AC6_anUnusualCallsignShowsANoticeAndIsSaved', async () => {
  await openDialog();
  await fillInWhatIsRequired();
  const callsign = screen.getByLabelText('Callsign');
  fireEvent.blur(callsign);
  expect(screen.queryByText(/doesn't look like a usual callsign/)).not.toBeInTheDocument();

  await fill('Callsign', 'Omaha Net');
  expect(await screen.findByText(/doesn't look like a usual callsign/)).toBeInTheDocument();
  press(/Create Group/);

  await expectClosed();
  expect(vi.mocked(createGroup).mock.calls[0]?.[0].body.callsign).toBe('Omaha Net');
});

test.each([
  [
    'more than 5 MB',
    new File([new Uint8Array(5 * 1024 * 1024 + 1)], 'a.png', LOGO),
    /at most 5 MB\. Ch/,
  ],
  ['another type', new File(['text'], 'a.pdf', { type: 'application/pdf' }), /Choose a JPG or PNG/],
])('A32_AC7_a logo with %s is refused before anything is sent', async (_, file, message) => {
  await openDialog();
  await fillInWhatIsRequired();
  chooseLogo('Logo (optional)', file);

  press(/Create Group/);
  expect(await screen.findByText(message)).toBeInTheDocument();
  expect(createGroup).not.toHaveBeenCalled();

  press('Remove logo');
  press(/Create Group/);
  await expectClosed();
  expect(changeGroupLogo).not.toHaveBeenCalled();
});

test('A32_AC8_ifOnlyTheLogoFailsTheGroupStaysAndTheLogoCanBeTriedAgain', async () => {
  vi.mocked(changeGroupLogo).mockRejectedValueOnce({
    code: 'LOGO_UNREADABLE',
    detail: "This file can't be used as a logo.",
  });
  const onCreated = await openDialog();
  await fillInWhatIsRequired();
  chooseLogo('Logo (optional)', LOGO);

  press(/Create Group/);

  const dialog = await screen.findByRole('dialog', { name: 'Your Group is created' });
  expect(within(dialog).getByRole('alert')).toHaveTextContent(
    "The Group is created, but without its logo. This file can't be used as a logo.",
  );
  expect(onCreated).toHaveBeenCalledTimes(1);
  expect(screen.queryByRole('button', { name: /Create Group/ })).not.toBeInTheDocument();

  chooseLogo('Logo', LOGO);
  press(/Save logo/);
  expect(await screen.findByText('The logo is saved.')).toBeInTheDocument();
  press('Done');
  await expectClosed();
  expect(createGroup).toHaveBeenCalledTimes(1);
  expect(changeGroupLogo).toHaveBeenCalledTimes(2);
});

test('A32_AC7_AC8_ifNcmIsBusyTheSameLogoCanBeSentAgainWithoutChoosingItAgain', async () => {
  vi.mocked(changeGroupLogo).mockRejectedValueOnce({
    code: 'LOGO_BUSY',
    detail: 'NCM is busy with other logos. Try again in a moment.',
  });
  await openDialog();
  await fillInWhatIsRequired();
  chooseLogo('Logo (optional)', LOGO);
  press(/Create Group/);
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM is busy with other logos.');
  expect(screen.getByText(/^logo\.png is still chosen\./)).toBeInTheDocument();

  press(/Save logo/);

  expect(await screen.findByText('The logo is saved.')).toBeInTheDocument();
  expect(vi.mocked(changeGroupLogo).mock.calls.map(([{ body }]) => body)).toEqual([LOGO, LOGO]);
  expect(vi.mocked(changeGroupLogo).mock.calls[1]?.[0].body).toBe(LOGO);
});

test('A32_AC9_AC10_managersAreAddedByCallsignOrInvitedByEmail', async () => {
  await openDialog();
  await fillInWhatIsRequired();
  await addManager('n0aaa');
  await addManager('new@example.com');
  await addManager('N0AAA');

  press(/Create Group/);

  expect(
    await screen.findByText('N0AAA now manages the Group and gets an email.'),
  ).toBeInTheDocument();
  expect(screen.getByText('An invitation is on its way to new@example.com.')).toBeInTheDocument();
  const sent = vi.mocked(inviteGroupManager).mock.calls.map(([{ body }]) => body);
  expect(sent).toEqual([{ callsign: 'N0AAA' }, { email: 'new@example.com' }]);
});

test('A32_AC9_anUnclaimedCallsignSuggestsAnEmailAddressWhichCanBeEnteredThere', async () => {
  vi.mocked(inviteGroupManager).mockRejectedValueOnce(NOT_CLAIMED);
  await openDialog();
  await fillInWhatIsRequired();
  await addManager('N0AAA');
  press(/Create Group/);
  expect(await screen.findByRole('alert')).toHaveTextContent(
    'N0AAA was not added. No User has claimed this callsign. Try adding the person by email address.',
  );

  await fill('Callsign or email address', 'new@example.com');
  press(/Try again/);

  expect(
    await screen.findByText('An invitation is on its way to new@example.com.'),
  ).toBeInTheDocument();
  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  expect(createGroup).toHaveBeenCalledTimes(1);
});

test('A32_AC9_whoAlreadyManagesTheGroupIsNoError', async () => {
  vi.mocked(inviteGroupManager).mockRejectedValue({ code: 'ALREADY_MANAGER', detail: 'Already.' });
  await openDialog();
  await fillInWhatIsRequired();
  await addManager('N0AAA');

  press(/Create Group/);

  expect(await screen.findByText('N0AAA already manages the Group.')).toBeInTheDocument();
  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
});

test('A32_AC12_aReachedLimitKeepsTheGroupAndTheOtherManagers', async () => {
  vi.mocked(inviteGroupManager).mockResolvedValueOnce(answer(undefined)).mockRejectedValueOnce({
    code: 'TOO_MANY_INVITATIONS',
    detail: 'Too many invitations were sent. Try again in an hour.',
  });
  const onCreated = await openDialog();
  await fillInWhatIsRequired();
  await addManager('first@example.com');
  await addManager('second@example.com');

  press(/Create Group/);

  expect(
    await screen.findByText('An invitation is on its way to first@example.com.'),
  ).toBeInTheDocument();
  expect(screen.getByRole('alert')).toHaveTextContent(
    'second@example.com was not added. Too many invitations were sent.',
  );
  expect(onCreated).toHaveBeenCalledTimes(1);
});

test('A32_AC3_aDoubleClickCreatesOneGroup', async () => {
  await openDialog();
  await fillInWhatIsRequired();
  const button = screen.getByRole('button', { name: /Create Group/ });

  fireEvent.click(button);
  fireEvent.click(button);

  await expectClosed();
  expect(createGroup).toHaveBeenCalledTimes(1);
});

test('A32_AC3_aRefusedGroupKeepsEverythingTyped', async () => {
  vi.mocked(createGroup).mockRejectedValueOnce({
    code: 'BAND_UNKNOWN',
    detail: "One of the Bands can't be chosen any more.",
  });
  const onCreated = await openDialog();
  await fillInWhatIsRequired();

  press(/Create Group/);

  expect(await screen.findByRole('alert')).toHaveTextContent('One of the Bands');
  expect(screen.getByLabelText('Group name')).toHaveValue(CLUB.name);
  expect(onCreated).not.toHaveBeenCalled();
});

test('A32_AC3_ifTheAnswerGetsLostTheNextTryFindsTheGroupInsteadOfCreatingASecondOne', async () => {
  const older = { ...CLUB, id: 'older' };
  vi.mocked(getGroups).mockResolvedValue(answer([older]));
  vi.mocked(createGroup).mockRejectedValueOnce(new TypeError('Failed to fetch'));
  const onCreated = await openDialog();
  await fillInWhatIsRequired();
  press(/Create Group/);
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');
  const created = { ...CLUB };
  vi.mocked(getGroups).mockResolvedValue(answer([older, created]));

  press(/Create Group/);

  await expectClosed();
  expect(createGroup).toHaveBeenCalledTimes(1);
  expect(onCreated).toHaveBeenCalledExactlyOnceWith(created);
});

test('A32_AC3_whatWasChangedAfterALostAnswerIsNotSavedAndTheDialogSaysSo', async () => {
  vi.mocked(createGroup).mockRejectedValueOnce(new TypeError('Failed to fetch'));
  const onCreated = await openDialog();
  await fillInWhatIsRequired();
  press(/Create Group/);
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');
  const created = { ...CLUB };
  vi.mocked(getGroups).mockResolvedValue(answer([created]));

  await fill('Group name', 'Corrected Name');
  await fill('Website (optional)', 'https://example.org');
  press(/Create Group/);

  await screen.findByRole('dialog', { name: 'Your Group is created' });
  expect(screen.getByRole('alert')).toHaveTextContent(
    "What you changed in the form after that isn't saved",
  );
  expect(screen.getByText(`${CLUB.name} is now among your Groups.`)).toBeInTheDocument();
  expect(createGroup).toHaveBeenCalledTimes(1);
  expect(onCreated).toHaveBeenCalledExactlyOnceWith(created);
  press('Done');
  await expectClosed();
});

test('A32_AC3_afterALostAnswerANewGroupWithAnotherCallsignIsNotTaken', async () => {
  vi.mocked(createGroup).mockRejectedValueOnce(new TypeError('Failed to fetch'));
  const onCreated = await openDialog();
  await fillInWhatIsRequired();
  press(/Create Group/);
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');
  vi.mocked(getGroups).mockResolvedValue(answer([{ ...CLUB, id: 'other', callsign: 'W9OTHER' }]));

  press(/Create Group/);

  await expectClosed();
  expect(createGroup).toHaveBeenCalledTimes(2);
  expect(onCreated).toHaveBeenCalledExactlyOnceWith(expect.objectContaining({ id: 'club' }));
});

test('A32_AC9_atMostTwentyManagersCanBeAddedAtOnce', async () => {
  await openDialog();
  for (let i = 0; i < 19; i++) press('Add Manager');
  expect(screen.getByRole('button', { name: 'Add Manager' })).toBeEnabled();

  press('Add Manager');

  expect(screen.getAllByLabelText('Callsign or email address')).toHaveLength(20);
  expect(screen.getByRole('button', { name: 'Add Manager' })).toBeDisabled();
});

test('A32_AC8_theSecondStepHasTheFocus', async () => {
  await openDialog();
  await fillInWhatIsRequired();
  await addManager('N0AAA');

  press(/Create Group/);

  const done = await screen.findByRole('button', { name: 'Done' });
  const focused = document.activeElement as HTMLElement;
  expect(screen.getByRole('dialog')).not.toBe(focused);
  expect(screen.getByRole('dialog')).toContainElement(focused);
  expect(focused).toContainElement(done);
});

test('A32_AC3_anUntouchedDialogClosesWithoutAQuestion', async () => {
  await openDialog();

  fireEvent.keyDown(document.body, { key: 'Escape' });

  await expectClosed();
});

test('A32_AC3_closingAsksBeforeWhatWasTypedIsLost', async () => {
  await openDialog();
  await fill('Group name', 'Example');

  fireEvent.keyDown(document.body, { key: 'Escape' });
  await question();
  press('Keep editing');
  expect(await screen.findByLabelText('Group name')).toHaveValue('Example');

  press('Close');
  await question();
  press('Close without creating');
  await expectClosed();
  expect(createGroup).not.toHaveBeenCalled();
});

test('A32_AC3_theBackButtonAsksToo', async () => {
  const router = await openDialogByItsAddress();
  await fill('Group name', 'Example');

  await act(() => router.navigate(-1));
  await question();
  expect(screen.getByRole('dialog', { name: 'Create a Group', hidden: true })).toBeInTheDocument();
  press('Keep editing');
  expect(router.state.location.search).toBe('?create-group');

  await act(() => router.navigate(-1));
  await question();
  press('Close without creating');
  expect(await screen.findByText('Page before')).toBeInTheDocument();
});

test('A32_AC3_theDialogWithAnAddressClosesAfterCreatingAndAfterTheQuestion', async () => {
  const router = await openDialogByItsAddress();
  await fill('Group name', 'Example');
  press('Close');
  await question();
  press('Close without creating');
  await expectClosed();
  expect(router.state.location.pathname + router.state.location.search).toBe('/groups');

  await act(() => router.navigate('/groups?create-group'));
  await screen.findByRole('dialog', { name: 'Create a Group' });
  await fillInWhatIsRequired();
  press(/Create Group/);

  await expectClosed();
  expect(router.state.location.pathname + router.state.location.search).toBe('/groups');
});

test('A32_AC3_theDialogStaysOpenWhileTheGroupIsCreated', async () => {
  const created = Promise.withResolvers<ReturnType<typeof answer<GroupResponse>>>();
  vi.mocked(createGroup).mockReturnValue(created.promise);
  await openDialog();
  await fillInWhatIsRequired();
  press(/Create Group/);
  await waitFor(() => {
    expect(createGroup).toHaveBeenCalled();
  });

  fireEvent.keyDown(document.body, { key: 'Escape' });

  expect(screen.getByRole('button', { name: /Creating the Group/ })).toBeDisabled();
  expect(screen.queryByRole('dialog', { name: /Close without/ })).not.toBeInTheDocument();
  created.reject(new TypeError('Failed to fetch'));
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');
  expect(screen.getByLabelText('Group name')).toHaveValue(CLUB.name);
  expect(screen.queryByRole('dialog', { name: /Close without/ })).not.toBeInTheDocument();
});
