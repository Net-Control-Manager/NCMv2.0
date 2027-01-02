import { useQueryClient } from '@tanstack/react-query';
import { useMemo } from 'react';
import { changeGroupInformation, type GroupResponse } from '../../../api';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { useGroupTypes } from '../../../hooks/useGroupTypes';
import {
  type GroupInformation,
  groupInformationSchema,
  toInformationRequest,
} from '../../../lib/groupRules';
import { groupQuery } from './useGroup';
import { useVersionedForm } from './useVersionedForm';

const toInformation = (group: GroupResponse): GroupInformation => ({
  name: group.name,
  groupType: group.groupType,
  loadedGroupType: { id: group.groupTypeId, name: group.groupType },
  callsign: group.callsign,
  website: group.website ?? '',
  description: group.description ?? '',
  version: group.version,
});

const FIELDS = ['name', 'groupType', 'callsign', 'website', 'description'] as const;

/** The form for what a Group says about itself. */
export function useInformationForm(group: GroupResponse) {
  const queryClient = useQueryClient();
  const { queryKey } = groupQuery(useGroupAccess(), group.id);
  const { data: groupTypes = [] } = useGroupTypes();
  const { mutateAsync } = useGroupChange(async (values: GroupInformation) => {
    const body = toInformationRequest(values, groupTypes);
    const { data } = await changeGroupInformation({ path: { groupId: group.id }, body });
    queryClient.setQueryData(queryKey, data);
    return toInformation(data);
  });

  return useVersionedForm({
    schema: groupInformationSchema,
    loaded: useMemo(() => toInformation(group), [group]),
    fields: FIELDS,
    send: mutateAsync,
    readLatest: () => {
      const latest = queryClient.getQueryData(queryKey);
      return latest && toInformation(latest);
    },
  });
}
