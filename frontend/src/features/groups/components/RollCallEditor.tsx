import type { RollCallResponse } from '../../../api';
import { Dialog } from '../../../components/Dialog';
import { Form } from '../../../components/Form';
import { LeaveQuestion } from '../../../components/LeaveQuestion';
import { TextField } from '../../../components/TextField';
import { useCloseQuestion } from '../../../hooks/useCloseQuestion';
import { useRollCallEditor } from '../hooks/useRollCallEditor';
import { CallsignList } from './CallsignList';

interface RollCallEditorProps {
  groupId: string;
  rollCall?: RollCallResponse;
  hasAddress: boolean;
  onSaved?: (rollCall: RollCallResponse) => void;
  onClose: () => void;
}

/** `RollCallDialog` while it is open. */
export function RollCallEditor({
  groupId,
  rollCall,
  hasAddress,
  onSaved,
  onClose,
}: RollCallEditorProps) {
  const { form, save, isNew } = useRollCallEditor({
    groupId,
    rollCall,
    onSaved: (saved) => {
      question.closeNow();
      onSaved?.(saved);
    },
  });
  const { isDirty, isSubmitting } = form.formState;
  const question = useCloseQuestion({
    isChanged: isDirty,
    isBusy: isSubmitting,
    hasAddress,
    onClose,
  });

  return (
    <>
      <Dialog
        title={isNew ? 'Create a Roll Call' : 'Edit Roll Call'}
        description="A list of callsigns in the order in which you call them."
        isOpen
        onClose={question.requestClose}
      >
        <Form
          form={form}
          onSubmit={save}
          submitLabel={isSubmitting ? 'Saving…' : isNew ? 'Create Roll Call' : 'Save Roll Call'}
          isWide
        >
          <TextField name="name" label="Roll Call name" autoComplete="off" />
          <CallsignList />
        </Form>
      </Dialog>
      <LeaveQuestion
        title="Close without saving the Roll Call?"
        description="What you changed isn't saved. It is lost if you close this."
        leaveLabel="Close without saving"
        isOpen={question.isOpen}
        onStay={question.stay}
        onLeave={question.leave}
      />
    </>
  );
}
