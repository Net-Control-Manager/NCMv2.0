import type { GroupResponse } from '../../../api';
import { Form } from '../../../components/Form';
import { GroupInformationFields } from '../../../components/GroupInformationFields';
import { StatusMessage } from '../../../components/StatusMessage';
import { useUnsavedWork } from '../../../hooks/useUnsavedWork';
import { useInformationForm } from '../hooks/useInformationForm';
import { InformationConflict } from './InformationConflict';

/** An emptied website or description is removed (spec A3.3 AC2). */
export function GroupInformationForm({ group }: { group: GroupResponse }) {
  const { form, save, discard, isSaved, hasConflict } = useInformationForm(group);
  useUnsavedWork(form.formState.isDirty);

  return (
    <div>
      <Form form={form} onSubmit={save} submitLabel="Save information" isWide>
        <GroupInformationFields />
        {hasConflict && <InformationConflict onDiscard={discard} />}
      </Form>
      <StatusMessage>{isSaved && 'The information is saved.'}</StatusMessage>
    </div>
  );
}
