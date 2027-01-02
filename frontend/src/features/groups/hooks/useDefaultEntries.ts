import { queryOptions, useQuery } from '@tanstack/react-query';
import { getDefaultEntries } from '../../../api';
import { ADMIN_GROUPS_QUERY_KEY } from '../../../lib/portalQueries';
import type { DefaultEntryKind } from '../defaultEntryKinds';

export const defaultEntriesQuery = ({ kind }: DefaultEntryKind) =>
  queryOptions({
    queryKey: [...ADMIN_GROUPS_QUERY_KEY, 'default-entries', kind],
    queryFn: async ({ signal }) => (await getDefaultEntries({ query: { kind }, signal })).data,
  });

/** For Admins: the default Group Types, Net Types or Bands, in the order in which they are offered. */
export function useDefaultEntries(entryKind: DefaultEntryKind) {
  return useQuery(defaultEntriesQuery(entryKind));
}
