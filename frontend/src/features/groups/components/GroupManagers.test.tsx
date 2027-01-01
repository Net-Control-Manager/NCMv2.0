import { act, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  deleteGroup,
  getAccount,
  getGroup,
  getGroupManagers,
  getManagerInvitations,
  type GroupManagerResponse,
  inviteGroupManager,
  logIn,
  removeGroupManager,
  withdrawManagerInvitation,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { GROUP_ID, madeUpGroup } from '../../../testing/madeUpGroup';
import { adminActsAs, answer, visitorIs } from '../../../testing/mockedApi';
import { openGroupPage } from '../openGroupPage';

vi.mock('../../../api');

const PAGE = `/groups/${GROUP_ID}`;
const ME: GroupManagerResponse = {
  id: 'me',
  isYou: true,
  callsign: 'W1TST',
  firstName: 'ROBIN',
  lastName: 'EXAMPLE',
};
const OTHER: GroupManagerResponse = { id: 'other', isYou: false, email: 'other@example.com' };
const INVITATION = {
  id: 'invitation',
  email: 'invited@example.com',
  expiresAt: '2027-01-08T12:00:00Z',
};
const GONE = { code: 'NOT_FOUND', detail: "This Group doesn't exist." };

const managersAre = (...managers: GroupManagerResponse[]) =>
  vi.mocked(getGroupManagers).mockResolvedValue(answer(managers));
const invitationsAre = (...invitations: (typeof INVITATION)[]) =>
  vi.mocked(getManagerInvitations).mockResolvedValue(answer(invitations));

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('USER');
  vi.mocked(getGroup).mockResolvedValue(answer(madeUpGroup()));
  managersAre(ME, OTHER);
  invitationsAre(INVITATION);
});

async function openManagers() {
  const router = openGroupPage(`${PAGE}/managers`);
  await screen.findByText('other@example.com');
  await screen.findByText('invited@example.com');
  return router;
}

const messageHasFocus = (text: RegExp | string) =>
  waitFor(() => {
    expect(screen.getByText(text).parentElement).toHaveFocus();
  });

test('A33_AC4_managersShowACallsignWithTheNameOrAnAddress', async () => {
  await openManagers();

  const list = within(screen.getByRole('list', { name: 'Group Managers' }));
  const [me, other] = list.getAllByRole('listitem');
  expect(me).toHaveTextContent('W1TST · ROBIN EXAMPLE (you)');
  expect(within(me as HTMLElement).getByRole('button')).toHaveAccessibleName('Leave this Group');
  expect(other).toHaveTextContent('other@example.com');
  expect(within(other as HTMLElement).getByRole('button')).toHaveAccessibleName(
    'Remove other@example.com',
  );
  const invitations = within(screen.getByRole('list', { name: 'Open invitations' }));
  expect(invitations.getByRole('listitem')).toHaveTextContent('invited@example.com · ends on');
});

test('A33_AC1_theManagersAreLoadedWithThePageAndNotWithTheirSection', async () => {
  openGroupPage(PAGE);

  await waitFor(() => {
    expect(getGroupManagers).toHaveBeenCalledOnce();
    expect(getManagerInvitations).toHaveBeenCalledOnce();
  });
});

test.each([
  ['w1new', { callsign: 'w1new' }, 'W1NEW now manages the Group and gets an email.'],
  [
    'new@example.com',
    { email: 'new@example.com' },
    'An invitation is on its way to new@example.com.',
  ],
])('A33_AC4_addingWorksAsInA32For"%s"', async (contact, body, message) => {
  await openManagers();
  vi.mocked(inviteGroupManager).mockResolvedValue(answer(undefined));
  invitationsAre(INVITATION, { ...INVITATION, id: 'new', email: 'loaded.again@example.com' });

  await fill('Callsign or email address', contact);
  press(/Add manager/);

  expect(await screen.findByText(message)).toBeInTheDocument();
  expect(inviteGroupManager).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID },
    body,
  });
  expect(await screen.findByText('loaded.again@example.com')).toBeInTheDocument();
  expect(screen.getByLabelText('Callsign or email address')).toHaveValue('');
});

test('A33_AC4_aRefusedManagerStaysInTheField', async () => {
  await openManagers();
  vi.mocked(inviteGroupManager).mockRejectedValue({
    code: 'CALLSIGN_NOT_CLAIMED',
    detail: 'No User has claimed this callsign.',
  });

  await fill('Callsign or email address', 'W1NEW');
  press(/Add manager/);

  expect(await screen.findByRole('alert')).toHaveTextContent('No User has claimed this callsign.');
  expect(screen.getByLabelText('Callsign or email address')).toHaveValue('W1NEW');
});

test('A33_AC4_anInvitationIsWithdrawnAfterAQuestion', async () => {
  await openManagers();
  vi.mocked(withdrawManagerInvitation).mockResolvedValue(answer(undefined));
  const button = 'Withdraw the invitation to invited@example.com';
  press(button);
  press('Cancel');
  expect(withdrawManagerInvitation).not.toHaveBeenCalled();

  press(button);
  invitationsAre();
  press('Withdraw invitation');

  await messageHasFocus('The invitation to invited@example.com is withdrawn.');
  expect(withdrawManagerInvitation).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID, invitationId: 'invitation' },
  });
  expect(screen.getByText('There are no open invitations.')).toBeInTheDocument();
});

test('A33_AC4_anInvitationThatWasJustAcceptedGoesAndThePageSaysWhy', async () => {
  await openManagers();
  vi.mocked(withdrawManagerInvitation).mockRejectedValue({
    code: 'NOT_FOUND',
    detail: "This invitation doesn't exist any more.",
  });
  press(/^Withdraw the invitation/);
  invitationsAre();
  press('Withdraw invitation');

  expect(await screen.findByRole('alert')).toHaveTextContent("doesn't exist any more");
  expect(screen.queryByText('invited@example.com')).not.toBeInTheDocument();
});

test('A33_AC5_anotherManagerIsRemovedAndThePageSuggestsTheInvitations', async () => {
  await openManagers();
  vi.mocked(removeGroupManager).mockResolvedValue(answer(undefined));
  press('Remove other@example.com');
  press('Cancel');
  expect(removeGroupManager).not.toHaveBeenCalled();

  press('Remove other@example.com');
  managersAre(ME);
  press('Remove manager');

  await messageHasFocus(/other@example.com no longer manages the Group. Look at the open/);
  expect(removeGroupManager).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID, managerId: 'other' },
  });
  expect(screen.queryByText('other@example.com')).not.toBeInTheDocument();
});

test('A33_AC5_whoLeavesGetsToMyGroupsAlsoWithUnsavedChanges', async () => {
  const router = await openManagers();
  vi.mocked(removeGroupManager).mockResolvedValue(answer(undefined));
  await fill('Callsign or email address', 'W1NEW');

  press('Leave this Group');
  press('Leave Group');

  expect(await screen.findByRole('heading', { name: 'My Groups' })).toBeInTheDocument();
  expect(removeGroupManager).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: GROUP_ID, managerId: 'me' },
  });
  expect(router.state.location.state).toEqual({
    arrivalMessage: 'You no longer manage Example Radio Club.',
  });
  // Without loading the Group again, which would be refused now.
  expect(getGroup).toHaveBeenCalledOnce();
});

test('A33_AC5_theOnlyManagerCannotLeaveAndReadsWhy', async () => {
  managersAre(ME);
  openGroupPage(`${PAGE}/managers`);

  const button = await screen.findByRole('button', { name: 'Leave this Group' });
  expect(button).toBeDisabled();
  expect(button).toHaveAccessibleDescription('To leave, add another manager first.');
});

test('A33_AC5_ifNcmRefusesTheLastActiveManagerThePageSaysWhy', async () => {
  await openManagers();
  vi.mocked(removeGroupManager).mockRejectedValue({
    code: 'LAST_MANAGER',
    detail: 'A Group needs at least one manager who can log in. Add another manager first.',
  });
  press('Leave this Group');
  press('Leave Group');

  expect(await screen.findByRole('alert')).toHaveTextContent('at least one manager who can log in');
  expect(screen.getByRole('button', { name: 'Leave this Group' })).toBeEnabled();
});

test('A33_AC8_whoWasRemovedMeanwhileSeesNotFound', async () => {
  await openManagers();
  vi.mocked(removeGroupManager).mockRejectedValue(GONE);
  vi.mocked(getGroup).mockRejectedValue(GONE);
  press('Remove other@example.com');
  press('Remove manager');

  expect(
    await screen.findByRole('heading', { name: "This page doesn't exist" }),
  ).toBeInTheDocument();
});

async function askToDelete() {
  const router = openGroupPage(PAGE);
  await screen.findByRole('button', { name: 'Delete this Group' });
  press('Delete this Group');
  expect(screen.getByRole('dialog')).toHaveTextContent('only an Admin can restore it');
  return router;
}

test('A33_AC7_deletingAsksForThePasswordIfTheLoginIsOld', async () => {
  vi.mocked(getAccount).mockResolvedValue(answer({ email: 'me@example.com' }));
  vi.mocked(logIn).mockResolvedValue(answer(undefined));
  vi.mocked(deleteGroup)
    .mockRejectedValueOnce({ code: 'RECENT_PASSWORD_REQUIRED', detail: 'Log in again.' })
    .mockResolvedValue(answer(undefined));
  const router = await askToDelete();

  press('Delete Group');
  expect(await screen.findByRole('dialog', { name: "Confirm it's you" })).toBeInTheDocument();
  await fill('Password', 'secret password');
  press(/Continue/);

  expect(await screen.findByRole('heading', { name: 'My Groups' })).toBeInTheDocument();
  expect(deleteGroup).toHaveBeenCalledTimes(2);
  expect(deleteGroup).toHaveBeenLastCalledWith({ path: { groupId: GROUP_ID } });
  expect(router.state.location.state).toEqual({ arrivalMessage: 'Example Radio Club is deleted.' });
  expect(getGroup).toHaveBeenCalledOnce();
  await act(() => router.navigate(-1));
  expect(screen.getByRole('heading', { name: 'My Groups' })).toBeInTheDocument();
});

test('A33_AC7_cancellingDeletesNothing', async () => {
  await askToDelete();

  press('Cancel');

  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(deleteGroup).not.toHaveBeenCalled();
});

test('A33_AC7_anAdminWhoActsAsTheUserCannotDelete', async () => {
  adminActsAs('user@example.com');
  openGroupPage(PAGE);

  const button = await screen.findByRole('button', { name: 'Delete this Group' });
  await waitFor(() => {
    expect(button).toBeDisabled();
  });
  expect(button).toHaveAccessibleDescription(/While you act as this User/);
});
