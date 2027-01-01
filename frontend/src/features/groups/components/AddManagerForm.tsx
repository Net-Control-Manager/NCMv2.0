import { Form } from '../../../components/Form';
import { ManagerField } from '../../../components/ManagerField';
import { StatusMessage } from '../../../components/StatusMessage';
import { useAddGroupManager } from '../../../hooks/useAddGroupManager';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { useUnsavedWork } from '../../../hooks/useUnsavedWork';
import { managerSchema } from '../../../lib/groupRules';

const EMPTY = { contact: '' };

/** As in the dialog for a new Group, but one at a time (spec A3.3 AC4). */
export function AddManagerForm({ groupId }: { groupId: string }) {
  const form = useSchemaForm(managerSchema, EMPTY);
  const { mutateAsync: addManager, data: success } = useAddGroupManager();
  useUnsavedWork(form.formState.isDirty);

  return (
    <>
      <p>
        Someone added by callsign is a manager at once. An email address gets an invitation that
        lasts 7 days.
      </p>
      <Form
        form={form}
        onSubmit={async ({ contact }) => {
          await addManager({ groupId, contact });
          form.reset(EMPTY);
        }}
        submitLabel="Add manager"
      >
        <ManagerField name="contact" />
      </Form>
      <StatusMessage>{success}</StatusMessage>
    </>
  );
}
