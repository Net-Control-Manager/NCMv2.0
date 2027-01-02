import type { GroupResponse } from '../../../api';
import { ChoicesProblem } from '../../../components/ChoicesProblem';
import { FieldPairs } from '../../../components/FieldPairs';
import { Form } from '../../../components/Form';
import { GroupCallsignField } from '../../../components/GroupCallsignField';
import { SelectField } from '../../../components/SelectField';
import { StatusMessage } from '../../../components/StatusMessage';
import { TextField } from '../../../components/TextField';
import { useGroupTypes } from '../../../hooks/useGroupTypes';
import { useUnsavedWork } from '../../../hooks/useUnsavedWork';
import { useGroupNamesForm } from '../hooks/useGroupNamesForm';
import { ConflictNotice } from './ConflictNotice';

const FIELD_LABELS = { name: 'Group name', callsign: 'Callsign', groupTypeId: 'Group Type' };

/**
 * What an Admin changes of a Group's information. Only the present Group Type and the default ones
 * can be chosen: a typed one would belong to the User who typed it (spec A3.7 §6).
 */
export function GroupNamesForm({ group }: { group: GroupResponse }) {
  const { form, save, discard, findChanged, isSaved, conflict } = useGroupNamesForm(group);
  const groupTypes = useGroupTypes();
  const typeNames: Record<string, string> = {
    [group.groupTypeId]: group.groupType,
    ...Object.fromEntries((groupTypes.data ?? []).map(({ id, name }) => [id, name])),
  };
  useUnsavedWork(form.formState.isDirty);

  return (
    <div>
      <Form form={form} onSubmit={save} submitLabel="Save information" isWide>
        <FieldPairs>
          <TextField name="name" label="Group name" autoComplete="off" />
          <GroupCallsignField />
          <SelectField name="groupTypeId" label="Group Type" options={typeNames} />
        </FieldPairs>
        <ChoicesProblem choices={groupTypes} name="Group Types" />
        {conflict && (
          <ConflictNotice
            subject="the Group"
            conflict={conflict}
            labels={FIELD_LABELS}
            describe={(field, saved) =>
              field === 'groupTypeId' ? (typeNames[saved.groupTypeId] ?? '') : saved[field]
            }
            findChanged={findChanged}
            onDiscard={discard}
          />
        )}
      </Form>
      <StatusMessage>{isSaved && 'The information is saved.'}</StatusMessage>
    </div>
  );
}
