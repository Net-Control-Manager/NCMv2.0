import type { GroupResponse } from '../../../api';
import { Form } from '../../../components/Form';
import { GroupInformationFields } from '../../../components/GroupInformationFields';
import { StatusMessage } from '../../../components/StatusMessage';
import { useUnsavedWork } from '../../../hooks/useUnsavedWork';
import { useInformationForm } from '../hooks/useInformationForm';
import { ConflictNotice } from './ConflictNotice';

const FIELD_LABELS = {
  name: 'Group name',
  callsign: 'Callsign',
  groupType: 'Group Type',
  website: 'Website',
  description: 'Description',
};

/** An emptied website or description is removed (spec A3.3 AC2). */
export function GroupInformationForm({ group }: { group: GroupResponse }) {
  const { form, save, discard, findChanged, isSaved, conflict } = useInformationForm(group);
  useUnsavedWork(form.formState.isDirty);

  return (
    <div>
      <Form form={form} onSubmit={save} submitLabel="Save information" isWide>
        <GroupInformationFields />
        {conflict && (
          <ConflictNotice
            subject="the Group"
            conflict={conflict}
            labels={FIELD_LABELS}
            describe={(field, saved) => saved[field]}
            findChanged={findChanged}
            onDiscard={discard}
          />
        )}
      </Form>
      <StatusMessage>{isSaved && 'The information is saved.'}</StatusMessage>
    </div>
  );
}
