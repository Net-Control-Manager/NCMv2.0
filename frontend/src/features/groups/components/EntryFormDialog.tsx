import type { ReactNode } from 'react';
import type { FieldValues, UseFormReturn } from 'react-hook-form';
import { Dialog } from '../../../components/Dialog';
import { Form } from '../../../components/Form';
import { LeaveQuestion } from '../../../components/LeaveQuestion';
import { useCloseQuestion } from '../../../hooks/useCloseQuestion';

/** What every dialog for an entry of a Group is told by the list that opens it. */
export interface EntryDialogProps<Entry> {
  /** The one to change, as it is when the dialog opens. Without it, a new one is created. */
  entry?: Entry;
  /** Whether it is open because of its address (`useDialogAddress`). */
  hasAddress: boolean;
  /** With what is saved. The dialog then closes itself. */
  onSaved?: (entry: Entry) => void;
  onClose: () => void;
}

interface EntryFormDialogProps<Entry, Values extends FieldValues> extends Omit<
  EntryDialogProps<Entry>,
  'entry'
> {
  /** What kind of entry it is, such as "Roll Call". */
  kindName: string;
  description: string;
  isWide?: boolean;
  isNew: boolean;
  form: UseFormReturn<Values>;
  /** Such as the one of `useEntrySave`. */
  save: (values: Values) => Promise<Entry>;
  /** The fields. */
  children: ReactNode;
}

/** An open dialog that creates or changes one entry of a Group, and asks before typed text is lost. */
export function EntryFormDialog<Entry, Values extends FieldValues>({
  kindName,
  description,
  isWide,
  isNew,
  form,
  save,
  hasAddress,
  onSaved,
  onClose,
  children,
}: EntryFormDialogProps<Entry, Values>) {
  const { isDirty, isSubmitting } = form.formState;
  const question = useCloseQuestion({
    isChanged: isDirty,
    isBusy: isSubmitting,
    hasAddress,
    onClose,
  });

  async function saveAndClose(values: Values) {
    const saved = await save(values);
    question.closeNow();
    onSaved?.(saved);
  }

  return (
    <>
      <Dialog
        title={isNew ? `Create a ${kindName}` : `Edit ${kindName}`}
        description={description}
        isWide={isWide}
        isOpen
        onClose={question.requestClose}
      >
        <Form
          form={form}
          onSubmit={saveAndClose}
          submitLabel={isSubmitting ? 'Saving…' : `${isNew ? 'Create' : 'Save'} ${kindName}`}
          isWide
        >
          {children}
        </Form>
      </Dialog>
      <LeaveQuestion
        title={`Close without saving the ${kindName}?`}
        description="What you changed isn't saved. It is lost if you close this."
        leaveLabel="Close without saving"
        isOpen={question.isOpen}
        onStay={question.stay}
        onLeave={question.leave}
      />
    </>
  );
}
