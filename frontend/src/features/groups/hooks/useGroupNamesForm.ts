import { useQueryClient } from '@tanstack/react-query';
import { useMemo } from 'react';
import { changeGroupNames, type GroupResponse } from '../../../api';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { type GroupNames, groupNamesSchema } from '../../../lib/groupRules';
import { groupQuery } from './useGroup';
import { useVersionedForm } from './useVersionedForm';

const toNames = ({ name, groupTypeId, callsign, version }: GroupResponse): GroupNames => ({
  name,
  groupTypeId,
  callsign,
  version,
});

const FIELDS = ['name', 'groupTypeId', 'callsign'] as const;

/** The form for the part of a Group's information that an Admin can change (spec A3.7 AC2). */
export function useGroupNamesForm(group: GroupResponse) {
  const queryClient = useQueryClient();
  const { queryKey } = groupQuery(useGroupAccess(), group.id);
  const { mutateAsync } = useGroupChange(async (body: GroupNames) => {
    const { data } = await changeGroupNames({ path: { groupId: group.id }, body });
    queryClient.setQueryData(queryKey, data);
    return toNames(data);
  });

  return useVersionedForm({
    schema: groupNamesSchema,
    loaded: useMemo(() => toNames(group), [group]),
    fields: FIELDS,
    send: mutateAsync,
    readLatest: () => {
      const latest = queryClient.getQueryData(queryKey);
      return latest && toNames(latest);
    },
  });
}
