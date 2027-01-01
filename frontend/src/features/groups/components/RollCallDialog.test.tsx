import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import { useState } from 'react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { changeRollCall, createRollCall, getRollCalls, type RollCallResponse } from '../../../api';
import { UnsavedWorkGuard } from '../../../components/UnsavedWorkGuard';
import { useUnsavedWork } from '../../../hooks/useUnsavedWork';
import { fill, press } from '../../../testing/form';
import { answer } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { RollCallDialog } from './RollCallDialog';

vi.mock('../../../api');

const MEMBERS: RollCallResponse = {
  id: 'members',
  name: 'Members',
  callsigns: ['W1A', 'W1B', 'W1C'],
  version: 3,
};
const CONFLICT = { code: 'CONFLICT', detail: 'Someone else changed this first. Load it again.' };
const ROW_HEIGHT = 40;

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(getRollCalls).mockResolvedValue(answer([MEMBERS]));
  vi.mocked(createRollCall).mockResolvedValue(answer({ ...MEMBERS, id: 'new', version: 0 }));
  vi.mocked(changeRollCall).mockResolvedValue(answer({ ...MEMBERS, version: 4 }));
  // jsdom has no layout, so each row gets its place from its number.
  vi.spyOn(Element.prototype, 'getBoundingClientRect').mockImplementation(function (this: Element) {
    const row = this.closest('li');
    const index = row ? [...(row.parentElement?.children ?? [])].indexOf(row) : 0;
    return new DOMRect(0, index * ROW_HEIGHT, 200, ROW_HEIGHT);
  });
});

afterEach(() => {
  vi.restoreAllMocks();
});

interface TestPageProps {
  rollCall?: RollCallResponse;
  onSaved: (rollCall: RollCallResponse) => void;
  onPageSubmit: () => void;
  hasUnsavedWork?: boolean;
}

/** Like the editor of a Net Template: a form that the dialog is a part of. */
function TestPage({ rollCall, onSaved, onPageSubmit, hasUnsavedWork = false }: TestPageProps) {
  const [isOpen, setIsOpen] = useState(false);
  useUnsavedWork(hasUnsavedWork);
  return (
    <form
      onSubmit={(event) => {
        event.preventDefault();
        onPageSubmit();
      }}
    >
      <button
        type="button"
        onClick={() => {
          setIsOpen(true);
        }}
      >
        Open
      </button>
      <RollCallDialog
        groupId="club"
        isOpen={isOpen}
        hasAddress={false}
        rollCall={rollCall}
        onSaved={onSaved}
        onClose={() => {
          setIsOpen(false);
        }}
      />
    </form>
  );
}

async function openDialog(options: { rollCall?: RollCallResponse; hasUnsavedWork?: boolean } = {}) {
  const onSaved = vi.fn();
  const onPageSubmit = vi.fn();
  const page = (
    <UnsavedWorkGuard isSamePage={(path) => path === '/page'}>
      <TestPage onSaved={onSaved} onPageSubmit={onPageSubmit} {...options} />
    </UnsavedWorkGuard>
  );
  const router = createMemoryRouter(
    [
      { path: '/before', element: <p>Page before</p> },
      { path: '/page', element: page },
    ],
    { initialEntries: ['/before', '/page'] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  screen.getByRole('button', { name: 'Open' }).focus();
  press('Open');
  await screen.findByRole('dialog');
  return { onSaved, onPageSubmit, router };
}

const openMembers = () => openDialog({ rollCall: MEMBERS });

const listed = () =>
  screen
    .queryAllByRole('button', { name: /^Remove / })
    .map((button) => button.getAttribute('aria-label')?.replace('Remove ', ''));

const newCallsign = () => screen.getByLabelText('Add a callsign');
const handleOf = (callsign: string) =>
  screen.getByRole('button', { name: new RegExp(`^Move ${callsign},`) });

async function add(callsign: string) {
  await fill('Add a callsign', callsign);
  // Prevented, or the browser would also send the form.
  expect(fireEvent.keyDown(newCallsign(), { key: 'Enter' })).toBe(false);
}

async function expectClosed() {
  await waitFor(() => {
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
}

/** dnd-kit starts to listen for the next key a moment after the handle was pressed. */
async function pressKey(target: Element, code: string) {
  fireEvent.keyDown(target, { key: code === 'Space' ? ' ' : code, code });
  await act(() => new Promise((resolve) => setTimeout(resolve, 30)));
}

test('A34_AC7_newCallsignsGoToTheEndInCapitalsAndEnterAddsThem', async () => {
  const { onSaved, onPageSubmit } = await openDialog();
  await fill('Roll Call name', ' Members ');
  await add(' w1c ');
  await add('w1a');
  await fill('Add a callsign', 'Red-Cross-2');
  press('Add');

  expect(listed()).toEqual(['W1C', 'W1A', 'RED-CROSS-2']);
  expect(newCallsign()).toHaveValue('');
  await waitFor(() => {
    expect(newCallsign()).toHaveFocus();
  });
  expect(screen.getByText('RED-CROSS-2 is added at place 3.')).toBeInTheDocument();
  expect(createRollCall).not.toHaveBeenCalled();

  press(/Create Roll Call/);
  await expectClosed();
  expect(createRollCall).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: 'club' },
    body: { name: 'Members', callsigns: ['W1C', 'W1A', 'RED-CROSS-2'] },
  });
  expect(onSaved).toHaveBeenCalledExactlyOnceWith(expect.objectContaining({ id: 'new' }));
  expect(onPageSubmit).not.toHaveBeenCalled();
  expect(screen.getByRole('button', { name: 'Open' })).toHaveFocus();
});

test.each([
  ['w1b', 'W1B is already in the list, at place 2.'],
  [' W1B ', 'W1B is already in the list, at place 2.'],
  ['W1AW/4', 'Use 3 to 20 letters, digits and hyphens.'],
  ['W1', 'Use 3 to 20 letters, digits and hyphens.'],
  ['---', 'Use 3 to 20 letters, digits and hyphens.'],
  ['W1AW K2ABC', 'Use 3 to 20 letters, digits and hyphens.'],
  [' ', 'Enter a callsign.'],
])('A34_AC7_theCallsign"%s"IsNotAdded', async (typed, reason) => {
  await openMembers();

  await add(typed);

  expect(await screen.findByText(reason)).toBeInTheDocument();
  expect(newCallsign()).toBeInvalid();
  expect(newCallsign()).toHaveValue(typed);
  expect(listed()).toEqual(['W1A', 'W1B', 'W1C']);
});

test('A34_AC7_aRollCallHasAtMost200Callsigns', async () => {
  const callsigns = Array.from({ length: 199 }, (_, index) => `W1T${index.toString()}`);
  await openDialog({ rollCall: { ...MEMBERS, callsigns } });

  await add('W1A');
  expect(screen.getByText('200 of at most 200 callsigns')).toBeInTheDocument();
  await add('W1B');

  expect(
    await screen.findByText('A Roll Call can have at most 200 callsigns.'),
  ).toBeInTheDocument();
  expect(listed()).toHaveLength(200);
});

test('A34_AC7_aTypedCallsignThatWasNotAddedIsNotForgotten', async () => {
  await openMembers();
  await fill('Add a callsign', 'W1D');

  press(/Save Roll Call/);

  expect(await screen.findByText(/Press “Add” to put this into the list/)).toBeInTheDocument();
  expect(changeRollCall).not.toHaveBeenCalled();
});

test('A34_AC7_nameAndCallsignsAreChangedWithTheVersionThatWasShown', async () => {
  const { onSaved } = await openMembers();
  await fill('Roll Call name', 'Friends');
  press('Remove W1B');
  await add('W1D');

  press(/Save Roll Call/);

  await expectClosed();
  expect(changeRollCall).toHaveBeenCalledExactlyOnceWith({
    path: { groupId: 'club', rollCallId: 'members' },
    query: { version: 3 },
    body: { name: 'Friends', callsigns: ['W1A', 'W1C', 'W1D'] },
  });
  expect(onSaved).toHaveBeenCalledExactlyOnceWith(expect.objectContaining({ version: 4 }));
});

test('A34_AC7_removingKeepsTheFocusNearby', async () => {
  await openMembers();

  press('Remove W1B');
  expect(screen.getByText('W1B is removed.')).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Remove W1C' })).toHaveFocus();
  press('Remove W1C');
  expect(screen.getByRole('button', { name: 'Remove W1A' })).toHaveFocus();
  press('Remove W1A');

  await waitFor(() => {
    expect(newCallsign()).toHaveFocus();
  });
  expect(screen.getByText('No callsigns yet')).toBeInTheDocument();
});

test('A34_AC7_aCallsignIsMovedByKeyboardAndScreenReadersHearWhere', async () => {
  await openMembers();
  const handle = handleOf('W1A');
  expect(handle).toHaveAccessibleDescription(/press Space or Enter on a handle/);
  handle.focus();

  await pressKey(handle, 'Space');
  expect(screen.getByText('W1A is picked up, at its old place 1 of 3.')).toBeInTheDocument();
  await pressKey(handle, 'ArrowDown');
  await pressKey(handle, 'ArrowDown');
  expect(screen.getByText('W1A is now over place 3 of 3.')).toBeInTheDocument();
  await pressKey(handle, 'Space');

  expect(listed()).toEqual(['W1B', 'W1C', 'W1A']);
  expect(screen.getByText('W1A is dropped at place 3 of 3.')).toBeInTheDocument();
  expect(handleOf('W1A')).toHaveAccessibleName('Move W1A, place 3');
  press(/Save Roll Call/);
  await expectClosed();
  expect(vi.mocked(changeRollCall).mock.lastCall?.[0].body.callsigns).toEqual([
    'W1B',
    'W1C',
    'W1A',
  ]);
});

test('A34_AC7_escapePutsTheCallsignBackAndOnlyTheNextOneClosesTheDialog', async () => {
  await openMembers();
  const handle = handleOf('W1A');

  await pressKey(handle, 'Enter');
  await pressKey(handle, 'ArrowDown');
  await pressKey(handle, 'Escape');

  expect(screen.getByText('W1A is back at place 1 of 3.')).toBeInTheDocument();
  expect(listed()).toEqual(['W1A', 'W1B', 'W1C']);
  expect(screen.getByRole('dialog', { name: 'Edit Roll Call' })).toBeInTheDocument();
  await pressKey(handle, 'Escape');
  await expectClosed();
});

test.each(['mouse', 'touch'])('A34_AC7_aCallsignIsMovedBy_%s', async (pointerType) => {
  await openMembers();
  const pointer = { pointerType, isPrimary: true, button: 0, clientX: 10 };
  const at = (row: number) => ({ ...pointer, clientY: row * ROW_HEIGHT + 20 });

  fireEvent.pointerDown(handleOf('W1C'), at(2));
  fireEvent.pointerMove(document, at(1));
  await act(() => new Promise((resolve) => setTimeout(resolve, 30)));
  fireEvent.pointerMove(document, at(0));
  await act(() => new Promise((resolve) => setTimeout(resolve, 30)));
  fireEvent.pointerUp(document, at(0));

  await waitFor(() => {
    expect(listed()).toEqual(['W1C', 'W1A', 'W1B']);
  });
  // So long, dnd-kit swallows the click that follows a drag, also in the next test.
  await new Promise((resolve) => setTimeout(resolve, 60));
});

test('A34_AC7_whileItIsSavedNothingCanBeChanged', async () => {
  const saved = Promise.withResolvers<ReturnType<typeof answer<RollCallResponse>>>();
  vi.mocked(changeRollCall).mockReturnValue(saved.promise);
  await openMembers();
  await fill('Roll Call name', 'Friends');
  press(/Save Roll Call/);
  await screen.findByRole('button', { name: /Saving…/ });

  expect(newCallsign()).toHaveAttribute('readonly');
  await add('W1D');
  press('Add');
  press('Remove W1A');
  await pressKey(handleOf('W1A'), 'Space');
  await pressKey(handleOf('W1A'), 'ArrowDown');
  await pressKey(handleOf('W1A'), 'Space');
  press('Close');

  expect(listed()).toEqual(['W1A', 'W1B', 'W1C']);
  expect(screen.getAllByRole('dialog')).toHaveLength(1);
  saved.resolve(answer(MEMBERS));
  await expectClosed();
});

test('A34_AC9_aConflictKeepsEverythingAndSavingAgainReplacesWhatIsSavedNow', async () => {
  await openMembers();
  await add('W1D');
  const theirs = { ...MEMBERS, name: 'Theirs', callsigns: ['W1Z'], version: 7 };
  vi.mocked(getRollCalls).mockResolvedValue(answer([theirs]));
  vi.mocked(changeRollCall).mockRejectedValueOnce(CONFLICT);

  press(/Save Roll Call/);

  expect(await screen.findByRole('alert')).toHaveTextContent('Saved now: “Theirs” with W1Z.');
  expect(listed()).toEqual(['W1A', 'W1B', 'W1C', 'W1D']);
  press(/Save Roll Call/);
  await expectClosed();
  expect(vi.mocked(changeRollCall).mock.lastCall?.[0]).toMatchObject({
    query: { version: 7 },
    body: { name: 'Members' },
  });
});

test('A34_AC9_aRollCallThatSomeoneDeletedCanBeCreatedAnew', async () => {
  await openMembers();
  await add('W1D');
  vi.mocked(getRollCalls).mockResolvedValue(answer([]));
  vi.mocked(changeRollCall).mockRejectedValueOnce({ code: 'NOT_FOUND', detail: 'Gone.' });

  press(/Save Roll Call/);

  expect(await screen.findByRole('alert')).toHaveTextContent(/deleted this Roll Call/);
  press(/Create Roll Call/);
  await expectClosed();
  expect(vi.mocked(createRollCall).mock.lastCall?.[0].body.callsigns).toHaveLength(4);
});

test('A34_AC7_closingAsksOnlyIfSomethingWasChanged', async () => {
  await openMembers();
  press('Close');
  await expectClosed();

  press('Open');
  await screen.findByRole('dialog', { name: 'Edit Roll Call' });
  press('Remove W1A');
  fireEvent.keyDown(document.body, { key: 'Escape' });
  const question = await screen.findByRole('dialog', { name: /without saving the Roll Call/ });
  fireEvent.click(within(question).getByRole('button', { name: 'Keep editing' }));
  expect(listed()).toEqual(['W1B', 'W1C']);

  press('Close');
  await screen.findByRole('dialog', { name: /without saving the Roll Call/ });
  press('Close without saving');
  await expectClosed();
  expect(changeRollCall).not.toHaveBeenCalled();
});

test('A34_AC2_theBackButtonClosesOnlyTheDialogIfThePageHasUnsavedWork', async () => {
  const { router } = await openDialog({ hasUnsavedWork: true });

  await act(() => router.navigate(-1));
  await expectClosed();
  expect(router.state.location.pathname).toBe('/page');

  press('Open');
  await screen.findByRole('dialog', { name: 'Create a Roll Call' });
  await fill('Roll Call name', 'New');
  await act(() => router.navigate(-1));
  await screen.findByRole('dialog', { name: /without saving the Roll Call/ });
  press('Close without saving');
  await expectClosed();
  expect(router.state.location.pathname).toBe('/page');

  await act(() => router.navigate(-1));
  expect(await screen.findByRole('dialog', { name: 'Leave without saving?' })).toBeInTheDocument();
});
