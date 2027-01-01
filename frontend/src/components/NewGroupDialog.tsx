import { useCloseQuestion } from '../hooks/useCloseQuestion';
import type { CreatedGroup } from '../hooks/useCreateGroup';
import { useNewGroup } from '../hooks/useNewGroup';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { EMPTY_GROUP, newGroupSchema } from '../lib/groupRules';
import { Dialog } from './Dialog';
import { Form } from './Form';
import { LeaveQuestion } from './LeaveQuestion';
import { NewGroupFields } from './NewGroupFields';
import { NewGroupOutcome } from './NewGroupOutcome';

interface NewGroupDialogProps {
  hasAddress: boolean;
  onCreated: (group: CreatedGroup) => void;
  onClose: () => void;
}

/** `CreateGroupDialog` while it is open. */
export function NewGroupDialog({ hasAddress, onCreated, onClose }: NewGroupDialogProps) {
  const form = useSchemaForm(newGroupSchema, EMPTY_GROUP);
  const { isDirty, isSubmitting } = form.formState;
  const { create, result } = useNewGroup(onCreated);
  const question = useCloseQuestion({
    isChanged: isDirty && !result,
    isBusy: isSubmitting,
    hasAddress,
    onClose,
  });

  return (
    <>
      <Dialog
        title={result ? 'Your Group is created' : 'Create a Group'}
        description={
          result
            ? `${result.group.name} is now among your Groups.`
            : 'A Group is an organization that hosts nets, such as a club. You become its manager.'
        }
        isWide={!result}
        isOpen
        onClose={question.requestClose}
      >
        {result ? (
          <NewGroupOutcome result={result} onDone={question.closeNow} />
        ) : (
          <Form
            form={form}
            onSubmit={async (newGroup) => {
              const { hasUnsavedChanges, failedLogo, managers } = await create(newGroup);
              if (!hasUnsavedChanges && !failedLogo && managers.length === 0) question.closeNow();
            }}
            submitLabel={isSubmitting ? 'Creating the Group…' : 'Create Group'}
            isWide
          >
            <NewGroupFields />
          </Form>
        )}
      </Dialog>
      <LeaveQuestion
        title="Close without creating the Group?"
        description="What you entered isn't saved. It is lost if you close this."
        leaveLabel="Close without creating"
        isOpen={question.isOpen}
        onStay={question.stay}
        onLeave={question.leave}
      />
    </>
  );
}
