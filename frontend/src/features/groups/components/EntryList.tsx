import { type ReactNode, useMemo, useState } from 'react';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { Button } from '../../../components/Button';
import { CompleteListTable } from '../../../components/CompleteListTable';
import { ConfirmDialog } from '../../../components/ConfirmDialog';
import { Icon } from '../../../components/Icon';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { explainConflict } from '../../../lib/problem';
import type { TableColumn } from '../../../lib/tableFeatures';
import { useAskedRemoval } from '../hooks/useAskedRemoval';
import type { SavedEntry } from '../savedEntry';
import type { EntryDialogProps } from './EntryFormDialog';

interface EntryListProps<Entry extends SavedEntry> {
  /** What kind of entry it is, such as "Roll Call". */
  kindName: string;
  /** The result of the query with all of them. */
  list: { data: Entry[] | undefined; error: unknown };
  /** One of them must have the ID `name`. Defined outside a component, so that it never changes. */
  columnsFor: (onEdit: (entry: Entry) => void) => TableColumn<Entry>[];
  remove: (entry: Entry) => Promise<unknown>;
  /** What will really happen if this one is deleted. */
  describeRemoval: (entry: Entry) => string;
  /** Whether the dialog for a new one is open. Its button stands at the top of the section. */
  isCreating: boolean;
  onStopCreating: () => void;
  /** The dialog for one entry, while it is open. */
  dialogFor: (props: EntryDialogProps<Entry>) => ReactNode;
}

/** A table of what a Group saves for its nets, where each entry is changed in a dialog. */
export function EntryList<Entry extends SavedEntry>({
  kindName,
  list: { data: entries, error: loadingError },
  columnsFor,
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
      return `The ${kindName} “${entry.name}” is deleted.`;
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
          `Another manager changed this ${kindName} first, so it isn't deleted. Delete it again if you still want to.`,
        )}
      >
        {isSavedShown ? `The ${kindName} “${savedName}” is saved.` : outcome.children}
      </ActionOutcome>
      {!entries && (loadingError ? <ProblemMessage error={loadingError} /> : <p>Loading…</p>)}
      {entries && (
        <CompleteListTable
          label={`${kindName}s`}
          columns={columns}
          rows={entries}
          initialSort={{ id: 'name', desc: false }}
          emptyText={`There are no ${kindName}s yet.`}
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
                aria-label={`Delete ${entry.name}`}
                onClick={() => {
                  setSavedName(undefined);
                  ask(entry);
                }}
              >
                Delete
              </Button>
            </>
          )}
        />
      )}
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
        title={`Delete this ${kindName}?`}
        description={asked ? describeRemoval(asked) : ''}
        confirmLabel={`Delete ${kindName}`}
        {...question}
      />
    </>
  );
}
