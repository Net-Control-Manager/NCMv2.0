import { queryOptions, useQuery } from '@tanstack/react-query';
import { groupQueryKey } from '../../../hooks/useGroups';
import type { GroupTextKind } from '../groupTextKinds';

export const groupTextsQuery = ({ list, getAll }: GroupTextKind, groupId: string) =>
  queryOptions({
    queryKey: [...groupQueryKey(groupId), list],
    queryFn: async ({ signal }) => (await getAll({ path: { groupId }, signal })).data,
  });

/** The Preambles or the Closings of a Group, by name, with their texts. */
export function useGroupTexts(kind: GroupTextKind, groupId: string) {
  return useQuery(groupTextsQuery(kind, groupId));
}
