import { useMutation, useQueryClient } from '@tanstack/react-query';
import { type GroupManagerResponse, type GroupResponse, removeGroupManager } from '../../../api';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { GROUPS_QUERY_KEY } from '../../../hooks/useGroups';
import { managerName } from '../managerName';
import { useGoneGroup } from './useGoneGroup';

/** Removes another manager, or this User, who then gets to My Groups. */
export function useRemoveManager({ id: groupId, name }: GroupResponse) {
  const queryClient = useQueryClient();
  const sayGroupIsGone = useGoneGroup();
  const removal = useGroupChange(async (manager: GroupManagerResponse) => {
    await removeGroupManager({ path: { groupId, managerId: manager.id } });
    return `${managerName(manager)} no longer manages the Group.`;
  });
  const leaving = useMutation({
    mutationFn: async ({ id: managerId }: GroupManagerResponse) => {
      await removeGroupManager({ path: { groupId, managerId } });
      await sayGroupIsGone(`You no longer manage ${name}.`);
    },
    // Someone else may have removed this User first.
    onError: () => queryClient.invalidateQueries({ queryKey: GROUPS_QUERY_KEY }),
  });

  /** `onSettled` does not run after leaving, because this page is gone then. */
  function remove(manager: GroupManagerResponse, onSettled: () => void) {
    removal.reset();
    leaving.reset();
    if (manager.isYou) leaving.mutate(manager, { onError: onSettled });
    else removal.mutate(manager, { onSettled });
  }

  return {
    remove,
    success: removal.data,
    error: removal.error ?? leaving.error,
    isPending: removal.isPending || leaving.isPending,
  };
}
