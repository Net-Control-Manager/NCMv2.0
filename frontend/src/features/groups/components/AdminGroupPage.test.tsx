import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeAll, beforeEach, expect, test, vi } from 'vitest';
import * as api from '../../../api';
import type { GroupFrequencyResponse, GroupResponse, ListedManagerResponse } from '../../../api';
import { GROUPS_QUERY_KEY } from '../../../hooks/useGroups';
import { ADMIN_GROUPS_QUERY_KEY } from '../../../lib/portalQueries';
import { fill, press } from '../../../testing/form';
import { GROUP_ID, madeUpGroup } from '../../../testing/madeUpGroup';
import { madeUpNetTemplate, madeUpRollCall } from '../../../testing/madeUpNetTemplate';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { openAdminGroupPage } from '../openGroupPage';
import { AdminGroupPage } from './AdminGroupPage';

vi.mock('../../../api');

const PAGE = `/admin/groups/${GROUP_ID}`;
const CODE_MISSING = { code: 'RECENT_CODE_REQUIRED', detail: 'Enter a code.' };
const CONFLICT = { code: 'CONFLICT', detail: 'Someone else changed this first. Load it again.' };
const path = { groupId: GROUP_ID };
const FREQUENCY: GroupFrequencyResponse = {
  id: 'first',
  bandId: '2m',
  bandName: '2 m',
  isBandRemoved: false,
  frequency: '146.520 MHz',
  version: 4,
};
const ACTIVE: ListedManagerResponse = {
  id: 'robin',
  callsign: 'N0AAA',
  firstName: 'ROBIN',
  lastName: 'EXAMPLE',
  email: 'robin@example.com',
  isSuspended: false,
};
const SUSPENDED: ListedManagerResponse = {
  id: 'kim',
  email: 'kim@example.com',
  isSuspended: true,
};
const text = (name: string) => ({
  id: name,
  name,
  text: `<p>The text of <strong>${name}</strong>.</p>`,
  dateAdded: '2026-12-31T12:00:00Z',
  version: 0,
});

/** What a User's page asks for. An Admin may not use these, and they would fill the wrong cache. */
const ENDPOINTS_OF_USERS = [
  api.getGroup,
  api.getGroups,
  api.getGroupTypes,
  api.getBands,
  api.getNetTypes,
  api.getGroupManagers,
  api.getManagerInvitations,
  api.getNetTemplates,
  api.getRollCalls,
  api.getPreambles,
  api.getClosings,
];

function savedIs(changes: Partial<GroupResponse>) {
  vi.mocked(api.getGroupAsAdmin).mockResolvedValue(answer(madeUpGroup(changes)));
}

/** NCM wants a new code, once. */
function codeIsMissingFor(endpoint: (...args: never[]) => Promise<unknown>) {
  vi.mocked(endpoint).mockRejectedValueOnce(CODE_MISSING);
}

// The first time, its code is compiled, which can take longer than a test waits.
beforeAll(() => import('../../../components/richTextParts'));

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN', 'NONE', ['TOTP']);
  savedIs({ frequencies: [FREQUENCY] });
  vi.mocked(api.getGroupManagersAsAdmin).mockResolvedValue(answer([ACTIVE, SUSPENDED]));
  vi.mocked(api.getManagerInvitationsAsAdmin).mockResolvedValue(
    answer([{ id: 'open', email: 'new@example.com', expiresAt: '2031-05-05T05:05:05Z' }]),
  );
  vi.mocked(api.getNetTemplatesAsAdmin).mockResolvedValue(answer([madeUpNetTemplate()]));
  vi.mocked(api.getRollCallsAsAdmin).mockResolvedValue(answer([madeUpRollCall()]));
  vi.mocked(api.getPreamblesAsAdmin).mockResolvedValue(answer([text('Welcome')]));
  vi.mocked(api.getClosingsAsAdmin).mockResolvedValue(answer([text('Goodbye')]));
  vi.mocked(api.getDefaultEntries).mockImplementation(({ query }: { query: { kind: string } }) =>
    Promise.resolve(
      answer(
        query.kind === 'BAND'
          ? [{ id: '70cm', name: '70 cm', version: 0 }]
          : [{ id: 'skywarn', name: 'SKYWARN', version: 0 }],
      ),
    ),
  );
});

const sectionOf = (name: string) => screen.findByRole('region', { name });
const dialogOf = (name: string) => screen.findByRole('dialog', { name });

async function enterCode() {
  await dialogOf("Confirm it's you");
  vi.mocked(api.enterSecondFactor).mockResolvedValue(answer(undefined));
  await fill('Code from your app', '123456');
  press(/Continue/);
}

test('AC2_anAdminChangesNameTypeAndCallsignWithTheVersionThatWasShown', async () => {
  openAdminGroupPage(PAGE);
  const type = await screen.findByLabelText('Group Type');
  await screen.findByRole('option', { name: 'SKYWARN' });
  // Only the present one and the default ones: an Admin has no own Group Types.
  expect(within(type).getAllByRole('option')).toHaveLength(2);
  const changed = madeUpGroup({ name: 'New name', version: 4 });
  vi.mocked(api.changeGroupNames).mockResolvedValue(answer(changed));
  vi.mocked(api.getGroupAsAdmin).mockResolvedValue(answer(changed));

  await fill('Group name', 'New name');
  press(/Save information/);

  expect(await screen.findByText('The information is saved.')).toBeInTheDocument();
  expect(api.changeGroupNames).toHaveBeenCalledExactlyOnceWith({
    path,
    body: { name: 'New name', groupTypeId: 'club', callsign: 'W1TST', version: 3 },
  });
});

test('AC5_anUntouchedGroupTypeStaysTheSameOneIfAnotherAdminRenamesItMeanwhile', async () => {
  openAdminGroupPage(PAGE);
  await fill('Group name', 'New name');
  savedIs({ groupType: 'Society' });
  act(() => {
    window.dispatchEvent(new Event('visibilitychange'));
  });
  expect(await screen.findByRole('option', { name: 'Society' })).toBeInTheDocument();
  expect(screen.getByLabelText('Group Type')).toHaveDisplayValue('Society');

  press(/Save information/);

  await waitFor(() => {
    expect(vi.mocked(api.changeGroupNames).mock.lastCall?.[0].body).toMatchObject({
      name: 'New name',
      groupTypeId: 'club',
    });
  });
});

test('AC2_ifAManagerChoseAnotherTypeFirstTheAdminSeesItsName', async () => {
  openAdminGroupPage(PAGE);
  await screen.findByRole('option', { name: 'SKYWARN' });
  fireEvent.change(screen.getByLabelText('Group Type'), { target: { value: 'skywarn' } });
  vi.mocked(api.changeGroupNames).mockRejectedValue(CONFLICT);
  savedIs({ groupType: 'Typed by a manager', groupTypeId: 'custom', version: 4 });

  press(/Save information/);

  expect(
    await screen.findByText('Typed by a manager', { selector: 'li span' }),
  ).toBeInTheDocument();
  expect(screen.getByLabelText('Group Type')).toHaveDisplayValue('SKYWARN');
});

test('AC6_aMissingCodeIsAskedForAndNothingTypedIsLost', async () => {
  openAdminGroupPage(PAGE);
  await fill('Group name', 'New name');
  codeIsMissingFor(api.changeGroupNames);
  vi.mocked(api.changeGroupNames).mockResolvedValue(
    answer(madeUpGroup({ name: 'New name', version: 4 })),
  );
  savedIs({ name: 'New name', version: 4 });

  press(/Save information/);
  await enterCode();

  expect(await screen.findByText('The information is saved.')).toBeInTheDocument();
  expect(api.changeGroupNames).toHaveBeenCalledTimes(2);
  expect(screen.getByLabelText('Group name')).toHaveValue('New name');
});

test('AC6_withoutACodeNothingIsChangedAndTheTypingStays', async () => {
  openAdminGroupPage(PAGE);
  await fill('Group name', 'New name');
  codeIsMissingFor(api.changeGroupNames);

  press(/Save information/);
  await dialogOf("Confirm it's you");
  press('Close');

  expect(await screen.findByText(/Nothing is changed, because/)).toBeInTheDocument();
  expect(api.changeGroupNames).toHaveBeenCalledOnce();
  const name = screen.getByLabelText('Group name');
  expect(name).toHaveValue('New name');
  expect(name).not.toHaveAttribute('readonly');
});

test('AC6_oneCodeIsEnoughForTwoChangesAtOnce', async () => {
  openAdminGroupPage(PAGE);
  await fill('Group name', 'New name');
  await fill('Callsign or email address', 'N0BBB');
  codeIsMissingFor(api.changeGroupNames);
  codeIsMissingFor(api.inviteGroupManagerAsAdmin);
  vi.mocked(api.changeGroupNames).mockResolvedValue(answer(madeUpGroup({ version: 4 })));

  press(/Save information/);
  // In another section, which is hidden.
  fireEvent.click(screen.getByRole('button', { name: /Add manager/, hidden: true }));
  await enterCode();

  await waitFor(() => {
    expect(api.changeGroupNames).toHaveBeenCalledTimes(2);
    expect(api.inviteGroupManagerAsAdmin).toHaveBeenCalledTimes(2);
  });
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
});

/** NCM answers the second change only after the code was sent. */
test('AC6_aChangeThatIsRefusedWhileTheCodeIsCheckedIsNotForgotten', async () => {
  openAdminGroupPage(PAGE);
  await fill('Group name', 'New name');
  await fill('Callsign or email address', 'N0BBB');
  codeIsMissingFor(api.changeGroupNames);
  vi.mocked(api.changeGroupNames).mockResolvedValue(answer(madeUpGroup({ version: 4 })));
  const invitation = Promise.withResolvers<never>();
  vi.mocked(api.inviteGroupManagerAsAdmin).mockReturnValueOnce(invitation.promise);
  press(/Save information/);
  fireEvent.click(screen.getByRole('button', { name: /Add manager/, hidden: true }));
  await dialogOf("Confirm it's you");
  const check = Promise.withResolvers<ReturnType<typeof answer<undefined>>>();
  vi.mocked(api.enterSecondFactor).mockReturnValue(check.promise);
  await fill('Code from your app', '123456');
  press(/Continue/);
  await waitFor(() => {
    expect(api.enterSecondFactor).toHaveBeenCalledOnce();
  });

  await act(async () => {
    invitation.reject(CODE_MISSING);
    await Promise.resolve();
  });
  check.resolve(answer(undefined));

  await waitFor(() => {
    expect(api.changeGroupNames).toHaveBeenCalledTimes(2);
    expect(api.inviteGroupManagerAsAdmin).toHaveBeenCalledTimes(2);
  });
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
});

test('AC2_ifAManagerSavedFirstTheAdminSeesWhatWouldBeReplaced', async () => {
  openAdminGroupPage(PAGE);
  await fill('Group name', 'Name of the Admin');
  vi.mocked(api.changeGroupNames).mockRejectedValue(CONFLICT);
  savedIs({ name: 'Name of a manager', version: 4 });

  press(/Save information/);

  expect(await screen.findByText(/Someone else changed the Group first/)).toBeInTheDocument();
  expect(screen.getByLabelText('Group name')).toHaveValue('Name of the Admin');
  expect(screen.getAllByText('Name of a manager')).not.toHaveLength(0);
});

test('AC2_anAdminChangesFrequenciesWithTheDefaultBandsAndThoseOfTheGroup', async () => {
  openAdminGroupPage(PAGE);
  await screen.findByRole('button', { name: /^Edit 146/ });
  press(/^Edit 146/);
  const band = screen.getByLabelText('Band');
  expect(await within(band).findByRole('option', { name: '70 cm' })).toBeInTheDocument();
  expect(within(band).getByRole('option', { name: '2 m' })).toBeInTheDocument();
  vi.mocked(api.changeGroupFrequencyAsAdmin).mockResolvedValue(answer(FREQUENCY));

  await fill('Frequency', '146.550 MHz');
  press(/Save frequency/);

  expect(await screen.findByText('The frequency is saved.')).toBeInTheDocument();
  expect(api.changeGroupFrequencyAsAdmin).toHaveBeenCalledWith({
    path: { groupId: GROUP_ID, frequencyId: 'first' },
    body: { bandId: '2m', frequency: '146.550 MHz', backupFrequency: undefined, version: 4 },
  });
});

test('AC2_anAdminAddsAndRemovesManagersAndWithdrawsInvitations', async () => {
  openAdminGroupPage(`${PAGE}/managers`);
  const section = within(await sectionOf('Group Managers'));
  expect(
    await section.findByText(/ROBIN EXAMPLE · robin@example.com/, { selector: 'p' }),
  ).toBeInTheDocument();
  expect(section.getByText(/Suspended$/, { selector: 'p' })).toHaveTextContent('kim@example.com');

  await fill('Callsign or email address', 'n0bbb');
  press(/Add manager/);
  expect(await section.findByText(/N0BBB now manages the Group/)).toBeInTheDocument();
  press('Remove N0AAA');
  press('Remove manager');
  expect(await section.findByText(/N0AAA no longer manages the Group/)).toBeInTheDocument();
  press('Withdraw the invitation to new@example.com');
  press('Withdraw invitation');
  expect(await section.findByText(/is withdrawn/)).toBeInTheDocument();

  expect(api.inviteGroupManagerAsAdmin).toHaveBeenCalledWith({ path, body: { callsign: 'n0bbb' } });
  expect(api.removeGroupManagerAsAdmin).toHaveBeenCalledWith({
    path: { groupId: GROUP_ID, managerId: 'robin' },
  });
  expect(api.withdrawManagerInvitationAsAdmin).toHaveBeenCalledWith({
    path: { groupId: GROUP_ID, invitationId: 'open' },
  });
});

test('AC2_theOnlyManagerCannotBeRemoved', async () => {
  vi.mocked(api.getGroupManagersAsAdmin).mockResolvedValue(answer([ACTIVE]));
  openAdminGroupPage(`${PAGE}/managers`);

  const button = await screen.findByRole('button', { name: 'Remove N0AAA' });

  expect(button).toBeDisabled();
  expect(button).toHaveAccessibleDescription('To remove this manager, add another one first.');
});

test('AC3_websiteDescriptionAndLogoAreShownButCannotBeChanged', async () => {
  savedIs({ logoVersion: 'seven' });
  openAdminGroupPage(PAGE);
  const section = await sectionOf('Group Information');
  const part = within(section).getByRole('region', { name: 'Website, description and logo' });

  expect(part).toHaveTextContent('https://example.org');
  expect(part).toHaveTextContent('We meet on Mondays.');
  expect(part).toHaveTextContent('Read-only.');
  expect(part.querySelector('img')).toHaveAttribute(
    'src',
    `/api/v1/admin/groups/${GROUP_ID}/logo?version=seven`,
  );
  expect(within(part).queryByRole('button')).not.toBeInTheDocument();
  expect(within(part).queryByRole('textbox')).not.toBeInTheDocument();
  expect(screen.queryByRole('button', { name: /Delete/ })).not.toBeInTheDocument();
});

test('AC3_netTemplatesAndRollCallsOpenOnlyToLookAt', async () => {
  openAdminGroupPage(`${PAGE}/templates`);
  const section = await sectionOf('Net Templates');
  expect(section).toHaveTextContent('Read-only.');
  await within(section).findByRole('button', { name: 'Monday Net' });
  await within(section).findByRole('button', { name: 'Officers' });
  // The names, and those that sort.
  for (const button of within(section).getAllByRole('button')) {
    expect(button).not.toHaveAccessibleName(/Create|Edit|Delete/);
  }

  press('Monday Net');
  const netTemplate = await dialogOf('Monday Net');
  expect(netTemplate).toHaveTextContent('{group} on {date}');
  expect(netTemplate).toHaveTextContent('Weekly');
  expect(netTemplate).toHaveTextContent('2m, 70cm');
  expect(netTemplate).toHaveTextContent('146.520 MHz (2m), backup 147.000 MHz');
  expect(netTemplate).toHaveTextContent('443.125 MHz (70cm), no backup');
  expect(netTemplate).toHaveTextContent('Officers');
  press('Close');
  press('Officers');

  const callsigns = within(await dialogOf('Officers')).getAllByRole('listitem');
  expect(callsigns.map(({ textContent }) => textContent)).toEqual(['N0AAA', 'N0BBB']);
});

test('AC3_preamblesAndClosingsOpenOnlyToLookAt', async () => {
  openAdminGroupPage(`${PAGE}/preambles`);
  const section = await sectionOf('Preambles & Closings');
  await within(section).findByRole('button', { name: 'Goodbye' });
  for (const button of within(section).getAllByRole('button')) {
    expect(button).not.toHaveAccessibleName(/Create|Edit|Delete/);
  }

  press('Welcome');

  const dialog = within(await dialogOf('Welcome'));
  expect((await dialog.findByText('Welcome', { selector: 'strong' })).tagName).toBe('STRONG');
  expect(dialog.queryByRole('textbox')).not.toBeInTheDocument();
});

test('AC3_poisAreComingLater', async () => {
  openAdminGroupPage(`${PAGE}/pois`);

  expect(await sectionOf('POIs')).toHaveTextContent('coming later');
});

test('AC3_anAdminNeverUsesTheEndpointsOfUsers', async () => {
  openAdminGroupPage(PAGE);
  await screen.findByRole('option', { name: 'SKYWARN' });
  await waitFor(() => {
    expect(api.getClosingsAsAdmin).toHaveBeenCalled();
  });

  for (const endpoint of ENDPOINTS_OF_USERS) expect(endpoint).not.toHaveBeenCalled();
});

test('AC3_whatAnAdminLoadsIsKeptApartFromTheGroupsOfAUser', async () => {
  const queryClient = new QueryClient();
  const router = createMemoryRouter(
    [{ path: '/admin/groups/:groupId/:section?', element: <AdminGroupPage /> }],
    { initialEntries: [PAGE] },
  );
  render(
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
  await screen.findByRole('option', { name: 'SKYWARN' });

  // The portal's data is removed when the Admin acts as a User, and a User's when that ends.
  expect(queryClient.getQueryCache().findAll({ queryKey: GROUPS_QUERY_KEY })).toEqual([]);
  expect(
    queryClient.getQueryCache().findAll({ queryKey: ADMIN_GROUPS_QUERY_KEY }).length,
  ).toBeGreaterThan(5);
});

test('AC4_aDeletedGroupCanOnlyBeLookedAtAndRestored', async () => {
  savedIs({ isDeleted: true, frequencies: [FREQUENCY] });
  openAdminGroupPage(PAGE);

  const information = await sectionOf('Group Information');
  await screen.findByText('kim@example.com');

  expect(screen.getByText('This Group is deleted.')).toBeInTheDocument();
  expect(information).toHaveTextContent('146.520 MHz');
  expect(screen.queryByRole('textbox')).not.toBeInTheDocument();
  expect(screen.queryByRole('button', { name: /Save|Edit|Remove|Add /, hidden: true })).toBeNull();
  // Its managers can't open it either, so acting as one doesn't help.
  expect(screen.queryByText(/act as that User/)).not.toBeInTheDocument();
});

test('AC4_restoringSaysWhatCameBackAndWhatDidNot', async () => {
  savedIs({ isDeleted: true });
  openAdminGroupPage(PAGE);
  await screen.findByText('This Group is deleted.');
  codeIsMissingFor(api.restoreGroup);
  vi.mocked(api.restoreGroup).mockResolvedValue(answer(madeUpGroup()));
  savedIs({});

  press('Restore this Group');
  press('Restore Group');
  await enterCode();

  const message = await screen.findByText(/Example Radio Club is restored/);
  expect(message).toHaveTextContent('These managers can open it again: N0AAA.');
  expect(message).toHaveTextContent('Its old invitations stay ended.');
  await waitFor(() => {
    expect(document.activeElement).toContainElement(message);
  });
  expect(screen.queryByText('This Group is deleted.')).not.toBeInTheDocument();
  expect(await screen.findByLabelText('Group name')).toBeInTheDocument();
});

test('AC4_ifNoManagerCanLogInTheMessageSaysSo', async () => {
  savedIs({ isDeleted: true });
  vi.mocked(api.getGroupManagersAsAdmin).mockResolvedValue(answer([SUSPENDED]));
  openAdminGroupPage(PAGE);
  await screen.findByText('This Group is deleted.');
  vi.mocked(api.restoreGroup).mockResolvedValue(answer(madeUpGroup()));
  savedIs({});

  press('Restore this Group');
  press('Restore Group');

  expect(await screen.findByText(/No manager can log in, so add one/)).toBeInTheDocument();
});

test('AC4_ifTheManagersCannotBeLoadedTheMessageSaysNothingAboutThem', async () => {
  savedIs({ isDeleted: true });
  vi.mocked(api.getGroupManagersAsAdmin).mockRejectedValue({ code: 'ANY', detail: 'Not now.' });
  openAdminGroupPage(PAGE);
  await screen.findByText('This Group is deleted.');
  vi.mocked(api.restoreGroup).mockResolvedValue(answer(madeUpGroup()));
  savedIs({});

  press('Restore this Group');
  press('Restore Group');

  expect(await screen.findByText(/Example Radio Club is restored/)).toHaveTextContent(
    /^Example Radio Club is restored\. Its old invitations stay ended\./,
  );
  expect(screen.queryByText(/No manager can log in/)).not.toBeInTheDocument();
});

test('AC2_aGroupThatIsDeletedMeanwhileOffersOnlyToRestoreIt', async () => {
  openAdminGroupPage(PAGE);
  await fill('Group name', 'New name');
  vi.mocked(api.changeGroupNames).mockRejectedValue({ code: 'NOT_FOUND', detail: 'Gone.' });
  savedIs({ isDeleted: true });

  press(/Save information/);

  expect(await screen.findByText('This Group is deleted.')).toBeInTheDocument();
  expect(screen.queryByLabelText('Group name')).not.toBeInTheDocument();
});

test('AC2_leavingAsksIfSomethingIsNotSavedButChangingTheSectionDoesNot', async () => {
  const router = openAdminGroupPage(PAGE);
  await fill('Group name', 'New name');

  await act(() => router.navigate(`${PAGE}/managers`));
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(await sectionOf('Group Managers')).toBeVisible();
  await act(() => router.navigate('/admin/groups'));

  expect(await dialogOf('Leave without saving?')).toBeInTheDocument();
});

test('AC3_aGroupOrSectionThatDoesNotExistSaysSo', async () => {
  vi.mocked(api.getGroupAsAdmin).mockRejectedValue({ code: 'NOT_FOUND', detail: 'Gone.' });
  const router = openAdminGroupPage(PAGE);

  expect(await screen.findByText("This page doesn't exist")).toBeInTheDocument();
  await act(() => router.navigate('/admin/groups/not-an-id'));
  expect(screen.getByText("This page doesn't exist")).toBeInTheDocument();
});
