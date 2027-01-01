import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useRef } from 'react';
import { createGroup, type CreateGroupRequest, getGroups, type GroupResponse } from '../api';
import { GROUPS_QUERY_KEY } from './useGroups';

/** What is always known of a Group that was just created. */
export type CreatedGroup = Pick<GroupResponse, 'id' | 'name' | 'callsign'>;

/**
 * Creates one Group, also if it must be sent again. If the connection breaks, NCM may have created
 * the Group though the answer never came. So each try first looks for it.
 */
export function useCreateGroup() {
  const queryClient = useQueryClient();
  const idsBefore = useRef<string[]>(undefined);

  return useMutation({
    mutationFn: async (body: CreateGroupRequest): Promise<CreatedGroup> => {
      const { data: groups } = await getGroups();
      idsBefore.current ??= groups.map(({ id }) => id);
      const created = groups.find(
        ({ id, name, callsign }) =>
          !idsBefore.current?.includes(id) && name === body.name && callsign === body.callsign,
      );
      return created ?? (await createGroup({ body })).data;
    },
    // Also after an error: a Band that was chosen may be gone.
    onSettled: () => {
      void queryClient.invalidateQueries({ queryKey: GROUPS_QUERY_KEY });
    },
  });
}
