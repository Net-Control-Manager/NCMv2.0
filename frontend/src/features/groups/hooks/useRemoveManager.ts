import { useMutation, useQueryClient } from '@tanstack/react-query';
import type { GroupResponse } from '../../../api';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useGroupChange } from '../../../hooks/useGroupChange';
import type { ShownManager } from '../../../lib/groupEndpoints';
import { managerName } from '../managerName';
import { useGoneGroup } from './useGoneGroup';

/** Removes another manager, or this User, who then gets to My Groups. */
export function useRemoveManager({ id: groupId, name }: GroupResponse) {
  const queryClient = useQueryClient();
  const { queryKey, endpoints } = useGroupAccess();
  const sayGroupIsGone = useGoneGroup();
  const removal = useGroupChange(async (manager: ShownManager) => {
    await endpoints.removeManager({ path: { groupId, managerId: manager.id } });
    return `${managerName(manager)} no longer manages the Group.`;
  });
  const leaving = useMutation({
    mutationFn: async ({ id: managerId }: ShownManager) => {
      await endpoints.removeManager({ path: { groupId, managerId } });
      await sayGroupIsGone(`You no longer manage ${name}.`);
    },
    // Someone else may have removed this User first.
    onError: () => queryClient.invalidateQueries({ queryKey }),
  });

  /** `onSettled` does not run after leaving, because this page is gone then. */
  function remove(manager: ShownManager, onSettled: () => void) {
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
