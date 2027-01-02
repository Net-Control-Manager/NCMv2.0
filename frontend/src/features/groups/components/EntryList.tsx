import { type ComponentProps, type ReactNode, useMemo, useState } from 'react';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { Button } from '../../../components/Button';
import { ConfirmDialog } from '../../../components/ConfirmDialog';
import { Icon } from '../../../components/Icon';
import { explainConflict } from '../../../lib/problem';
import type { TableColumn } from '../../../lib/tableFeatures';
import { useAskedRemoval } from '../hooks/useAskedRemoval';
import type { SavedEntry } from '../savedEntry';
import type { EntryDialogProps } from './EntryFormDialog';
import { EntryTable } from './EntryTable';

interface EntryListProps<Entry extends SavedEntry> {
  /** What kind of entry it is, such as "Roll Call". */
  kindName: string;
  /** The result of the query with all of them. */
  list: { data: Entry[] | undefined; error: unknown };
  /** Defined outside a component, so that it never changes. */
  columnsFor: (onEdit: (entry: Entry) => void) => TableColumn<Entry>[];
  initialSort?: ComponentProps<typeof EntryTable>['initialSort'];
  /** What it is called to take an entry away. */
  removal?: { verb: string; done: string };
  remove: (entry: Entry) => Promise<unknown>;
  /** What will really happen if this one is deleted. */
  describeRemoval: (entry: Entry) => string;
  /** Whether the dialog for a new one is open. Its button stands at the top of the section. */
  isCreating: boolean;
  onStopCreating: () => void;
  /** The dialog for one entry, while it is open. */
  dialogFor: (props: EntryDialogProps<Entry>) => ReactNode;
}

const DELETION = { verb: 'Delete', done: 'deleted' };

/** A table of what a Group saves for its nets, where each entry is changed in a dialog. */
export function EntryList<Entry extends SavedEntry>({
  kindName,
  list,
  columnsFor,
  initialSort,
  removal: { verb, done } = DELETION,
  remove,
  describeRemoval,
  isCreating,
  onStopCreating,
  dialogFor,
}: EntryListProps<Entry>) {
  const [edited, setEdited] = useState<Entry>();
  const [savedName, setSavedName] = useState<string>();
  const { asked, ask, isPending, forgetOutcome, outcome, question } = useAskedRemoval(
    async (entry: Entry) => {
      await remove(entry);
      return `The ${kindName} “${entry.name}” is ${done}.`;
    },
  );
  const columns = useMemo(() => columnsFor(setEdited), [columnsFor]);
  // Not behind an open dialog, where screen readers ignore it.
  const isSavedShown = savedName && !edited && !isCreating;

  function showSaved({ name }: Entry) {
    forgetOutcome();
    setSavedName(name);
  }

  return (
    <>
      <ActionOutcome
        {...outcome}
        error={explainConflict(
          outcome.error,
          `Someone else changed this ${kindName} first, so it isn't ${done}. ${verb} it again if you still want to.`,
        )}
      >
        {isSavedShown ? `The ${kindName} “${savedName}” is saved.` : outcome.children}
      </ActionOutcome>
      <EntryTable
        kindName={kindName}
        list={list}
        columns={columns}
        initialSort={initialSort}
        rowActions={(entry) => (
          <>
            <Button
              variant="secondary"
              aria-label={`Edit ${entry.name}`}
              onClick={() => {
                setEdited(entry);
              }}
            >
              <Icon name="pencil" />
            </Button>
            <Button
              variant="secondary"
              isBusy={isPending}
              aria-label={`${verb} ${entry.name}`}
              onClick={() => {
                setSavedName(undefined);
                ask(entry);
              }}
            >
              {verb}
            </Button>
          </>
        )}
      />
      {isCreating && dialogFor({ hasAddress: true, onSaved: showSaved, onClose: onStopCreating })}
      {edited &&
        dialogFor({
          entry: edited,
          hasAddress: false,
          onSaved: showSaved,
          onClose: () => {
            setEdited(undefined);
          },
        })}
      <ConfirmDialog
        title={`${verb} this ${kindName}?`}
        description={asked ? describeRemoval(asked) : ''}
        confirmLabel={`${verb} ${kindName}`}
        {...question}
      />
    </>
  );
}
