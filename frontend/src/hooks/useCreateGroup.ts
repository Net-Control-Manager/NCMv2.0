import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useRef } from 'react';
import { createGroup, type CreateGroupRequest, getGroups, type GroupResponse } from '../api';
import { readProblem } from '../lib/problem';
import { GROUPS_QUERY_KEY } from './useGroups';

/** What is always known of a Group that was just created. */
export type CreatedGroup = Pick<GroupResponse, 'id' | 'name' | 'callsign'>;

interface CreateGroupResult {
  group: CreatedGroup;
  /** An earlier try had created the Group already, with other information than the last one. */
  hasUnsavedChanges: boolean;
}

/**
 * Creates one Group, also if it must be sent again. If the connection breaks, NCM may have created
 * the Group though the answer never came. So each try first looks for the Groups of these tries.
 */
export function useCreateGroup() {
  const queryClient = useQueryClient();
  const idsBefore = useRef<string[]>(undefined);
  const unansweredTries = useRef<CreateGroupRequest[]>([]);

  return useMutation({
    mutationFn: async (body: CreateGroupRequest): Promise<CreateGroupResult> => {
      const { data: groups } = await getGroups();
      idsBefore.current ??= groups.map(({ id }) => id);
      const newGroups = groups.filter(({ id }) => !idsBefore.current?.includes(id));
      for (const sent of unansweredTries.current) {
        const group = newGroups.find(
          ({ name, callsign }) => name === sent.name && callsign === sent.callsign,
        );
        if (group) {
          return { group, hasUnsavedChanges: JSON.stringify(sent) !== JSON.stringify(body) };
        }
      }
      return { group: (await createGroup({ body })).data, hasUnsavedChanges: false };
    },
    onError: (error, body) => {
      if (!readProblem(error)) unansweredTries.current.push(body);
    },
    // Also after an error: a Band that was chosen may be gone.
    onSettled: () => {
      void queryClient.invalidateQueries({ queryKey: GROUPS_QUERY_KEY });
    },
  });
}
