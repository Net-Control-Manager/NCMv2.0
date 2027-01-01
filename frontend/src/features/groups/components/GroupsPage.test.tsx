import { act, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  acceptGroupInvitation,
  declineGroupInvitation,
  getGroupInvitations,
  getGroups,
} from '../../../api';
import { press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import type { ArrivalState } from '../arrivalMessage';
import { GroupsPage } from './GroupsPage';

vi.mock('../../../api');

const CLUB = { id: 'club', name: 'Example Radio Club', callsign: 'W1TST', logoVersion: 'v1' };
const SKYWARN = { id: 'skywarn', name: 'Example SKYWARN', callsign: 'N0AAA' };
const INVITATION = {
  id: 'invitation',
  groupName: 'Example SKYWARN',
  groupCallsign: 'N0AAA',
  expiresAt: '2027-01-08T12:00:00Z',
};

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('USER');
  vi.mocked(getGroups).mockResolvedValue(answer([CLUB]));
  vi.mocked(getGroupInvitations).mockResolvedValue(answer([]));
});

function openPage(state?: ArrivalState) {
  const router = createMemoryRouter(
    [
      { path: '/groups', element: <GroupsPage /> },
      { path: '/', element: <h1>Home</h1> },
    ],
    {
      initialEntries: [{ pathname: '/groups', state }],
    },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

test('A32_AC2_eachGroupIsACardWithLogoNameAndCallsign', async () => {
  vi.mocked(getGroups).mockResolvedValue(answer([CLUB, SKYWARN]));
  openPage();

  const list = await screen.findByRole('list', { name: 'Groups that you manage' });
  const [club, skywarn] = within(list).getAllByRole('listitem');
  expect(club).toHaveTextContent('Example Radio ClubW1TST');
  expect(club?.querySelector('img')).toHaveAttribute('src', '/api/v1/groups/club/logo?version=v1');
  expect(skywarn).toHaveTextContent('Example SKYWARNN0AAA');
  expect(skywarn?.querySelector('img')).toBeNull();
  expect(screen.getByRole('link', { name: 'Manage Group: Example Radio Club' })).toHaveAttribute(
    'href',
    '/groups/club',
  );
});

test('A32_AC2_someoneWithoutAGroupReadsWhatToDo', async () => {
  vi.mocked(getGroups).mockResolvedValue(answer([]));
  openPage();

  expect(await screen.findByText(/You don't manage a Group yet/)).toBeInTheDocument();
});

test('A32_AC2_anErrorIsShownInsteadOfTheGroups', async () => {
  vi.mocked(getGroups).mockRejectedValue(new Error('offline'));
  openPage();

  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');
});

test('A33_AC5_AC7_myGroupsSaysWhichGroupIsGoneAndPutsTheFocusThere', async () => {
  openPage({ arrivalMessage: 'Example SKYWARN is deleted.' });

  const message = await screen.findByText('Example SKYWARN is deleted.');
  expect(message.parentElement).toHaveFocus();
});

test('A33_AC5_AC7_myGroupsSaysOnlyOnceWhichGroupIsGone', async () => {
  const router = openPage({ arrivalMessage: 'Example SKYWARN is deleted.' });
  await screen.findByText('Example SKYWARN is deleted.');
  expect(router.state.location).toMatchObject({ pathname: '/groups', state: null });

  await act(() => router.navigate('/'));
  await act(() => router.navigate(-1));

  expect(await screen.findByText('Example Radio Club')).toBeInTheDocument();
  expect(screen.queryByText(/is deleted/)).not.toBeInTheDocument();
});

test('A33_AC5_whoManagesAGroupAgainDoesNotReadThatItIsGone', async () => {
  vi.mocked(getGroupInvitations).mockResolvedValue(answer([INVITATION]));
  vi.mocked(acceptGroupInvitation).mockResolvedValue(answer(undefined));
  openPage({ arrivalMessage: 'You no longer manage Example SKYWARN.' });
  await screen.findByText(/You are invited to manage/);
  expect(screen.getByText(/You no longer manage/)).toBeInTheDocument();

  press('Accept: Example SKYWARN');

  expect(await screen.findByText('You now manage Example SKYWARN.')).toBeInTheDocument();
  expect(screen.queryByText(/You no longer manage/)).not.toBeInTheDocument();
});

test('A32_AC11_withoutInvitationsThePageDoesNotMentionThem', async () => {
  openPage();
  await screen.findByText('Example Radio Club');

  expect(screen.queryByText('Invitations')).not.toBeInTheDocument();
});

test('A32_AC11_acceptingAnInvitationAddsTheGroupAndMovesTheFocusToTheMessage', async () => {
  vi.mocked(getGroupInvitations).mockResolvedValue(answer([INVITATION]));
  const accepted = Promise.withResolvers<ReturnType<typeof answer<undefined>>>();
  vi.mocked(acceptGroupInvitation).mockReturnValue(accepted.promise);
  openPage();
  await screen.findByText(/You are invited to manage/);
  await screen.findByText('Example Radio Club');
  vi.mocked(getGroupInvitations).mockResolvedValue(answer([]));
  vi.mocked(getGroups).mockResolvedValue(answer([CLUB, SKYWARN]));

  press('Accept: Example SKYWARN');
  await waitFor(() => {
    expect(screen.getByRole('button', { name: /^Accept/ })).toHaveAttribute('aria-disabled');
  });
  press('Accept: Example SKYWARN');
  accepted.resolve(answer(undefined));

  const message = await screen.findByText('You now manage Example SKYWARN.');
  expect(acceptGroupInvitation).toHaveBeenCalledExactlyOnceWith({ path: { id: 'invitation' } });
  expect(await screen.findByRole('heading', { name: 'Example SKYWARN' })).toBeInTheDocument();
  expect(screen.queryByText('Invitations')).not.toBeInTheDocument();
  await waitFor(() => {
    expect(message.parentElement).toHaveFocus();
  });
});

test('A32_AC11_decliningAsksFirst', async () => {
  vi.mocked(getGroupInvitations).mockResolvedValue(answer([INVITATION]));
  vi.mocked(declineGroupInvitation).mockResolvedValue(answer(undefined));
  openPage();
  await screen.findByText(/You are invited to manage/);

  press('Decline: Example SKYWARN');
  press('Cancel');
  expect(declineGroupInvitation).not.toHaveBeenCalled();

  vi.mocked(getGroupInvitations).mockResolvedValue(answer([]));
  press('Decline: Example SKYWARN');
  press('Decline');

  expect(await screen.findByText(/You declined the invitation/)).toBeInTheDocument();
  expect(declineGroupInvitation).toHaveBeenCalledExactlyOnceWith({ path: { id: 'invitation' } });
  expect(screen.queryByText('Invitations')).not.toBeInTheDocument();
});

test('A32_AC11_anInvitationThatHasEndedGoesAndThePageSaysWhy', async () => {
  vi.mocked(getGroupInvitations).mockResolvedValue(answer([INVITATION]));
  vi.mocked(acceptGroupInvitation).mockRejectedValue({
    code: 'NOT_FOUND',
    detail: "This invitation doesn't exist any more.",
  });
  openPage();
  await screen.findByText(/You are invited to manage/);
  vi.mocked(getGroupInvitations).mockResolvedValue(answer([]));

  press('Accept: Example SKYWARN');

  expect(await screen.findByRole('alert')).toHaveTextContent("doesn't exist any more");
  await waitFor(() => {
    expect(screen.queryByText('Invitations')).not.toBeInTheDocument();
  });
});
