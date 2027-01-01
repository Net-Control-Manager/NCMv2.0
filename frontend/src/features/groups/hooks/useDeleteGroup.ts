import { deleteGroup, type GroupResponse } from '../../../api';
import { useSensitiveAction } from '../../../hooks/useSensitiveAction';
import { useGoneGroup } from './useGoneGroup';

/** The API tells the other managers by email. */
export function useDeleteGroup({ id: groupId, name }: GroupResponse) {
  const sayGroupIsGone = useGoneGroup();
  return useSensitiveAction(async () => {
    const answer = await deleteGroup({ path: { groupId } });
    await sayGroupIsGone(`${name} is deleted.`);
    return answer;
  });
}
