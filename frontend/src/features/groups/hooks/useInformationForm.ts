import { useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { changeGroupInformation, type GroupResponse } from '../../../api';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { type GroupInformation, groupInformationSchema } from '../../../lib/groupRules';
import { isConflict } from '../../../lib/problem';
import { groupQuery } from './useGroup';

const toInformation = (group: GroupResponse): GroupInformation => ({
  name: group.name,
  groupType: group.groupType,
  callsign: group.callsign,
  website: group.website ?? '',
  description: group.description ?? '',
  version: group.version,
});

const FIELDS = ['name', 'groupType', 'callsign', 'website', 'description'] as const;

/**
 * The form for what a Group says about itself. It follows what other managers save until someone
 * types in it. From then on it keeps the version that the typing is based on, so that NCM refuses
 * to overwrite a change that this manager hasn't seen (spec A3.3 AC6).
 */
export function useInformationForm(group: GroupResponse) {
  const queryClient = useQueryClient();
  const { queryKey } = groupQuery(group.id);
  const form = useSchemaForm(groupInformationSchema, toInformation(group));
  const { isDirty, isSubmitting } = form.formState;
  const [outcome, setOutcome] = useState<'SAVED' | 'CONFLICT'>();
  const { mutateAsync } = useGroupChange(async (body: GroupInformation) => {
    const { data } = await changeGroupInformation({ path: { groupId: group.id }, body });
    queryClient.setQueryData(queryKey, data);
    return data;
  });

  useEffect(() => {
    // Not while saving: the reset would open the fields, and the answer would replace the typing.
    if (!isDirty && !isSubmitting) form.reset(toInformation(group));
  }, [form, group, isDirty, isSubmitting]);

  async function save(information: GroupInformation) {
    try {
      form.reset(toInformation(await mutateAsync(information)));
      setOutcome('SAVED');
    } catch (error) {
      const latest = queryClient.getQueryData(queryKey);
      if (!isConflict(error) || latest?.version === information.version || !latest) throw error;
      takeOver(toInformation(latest));
    }
  }

  /** What was typed stays. The other fields show what is saved now. */
  function takeOver(latest: GroupInformation) {
    const typed = form.getValues();
    const base = form.formState.defaultValues;
    const ownFields = FIELDS.filter(
      (field) => typed[field] !== base?.[field] && typed[field] !== latest[field],
    );
    form.reset(latest);
    ownFields.forEach((field) => {
      form.setValue(field, typed[field], { shouldDirty: true });
    });
    // If both typed the same, there is nothing left to save.
    setOutcome(ownFields.length > 0 ? 'CONFLICT' : 'SAVED');
  }

  function discard() {
    // First, because the form forgets its fields for a moment when it is reset.
    form.setFocus('name');
    form.reset(toInformation(group));
    setOutcome(undefined);
  }

  return {
    form,
    save,
    discard,
    isSaved: outcome === 'SAVED' && !isDirty,
    hasConflict: outcome === 'CONFLICT' && isDirty,
  };
}
