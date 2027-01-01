import { queryOptions, useQuery } from '@tanstack/react-query';
import { type GroupAccess, groupQueryKey, useGroupAccess } from '../../../hooks/useGroupAccess';
import type { GroupTextKind } from '../groupTextKinds';

export const groupTextsQuery = (
  access: GroupAccess,
  { list, getAll }: GroupTextKind,
  groupId: string,
) =>
  queryOptions({
    queryKey: [...groupQueryKey(access, groupId), list],
    queryFn: async ({ signal }) =>
      (await access.endpoints[getAll]({ path: { groupId }, signal })).data,
  });

/** The Preambles or the Closings of a Group, by name, with their texts. */
export function useGroupTexts(kind: GroupTextKind, groupId: string) {
  return useQuery(groupTextsQuery(useGroupAccess(), kind, groupId));
}
