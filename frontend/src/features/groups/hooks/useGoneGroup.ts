import { useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router';
import { GROUPS_QUERY_KEY } from '../../../hooks/useGroups';
import { useUnsavedWorkOfPage } from '../../../hooks/useUnsavedWork';
import type { ArrivalState } from '../arrivalMessage';

/**
 * Goes to My Groups after this User lost a Group on purpose, and says so there. The Group itself
 * isn't loaded again, because the page would say "not found" for a moment.
 */
export function useGoneGroup() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { forgetAll } = useUnsavedWorkOfPage();

  return async (arrivalMessage: string) => {
    forgetAll();
    queryClient.removeQueries({ queryKey: [...GROUPS_QUERY_KEY, 'list'] });
    const state: ArrivalState = { arrivalMessage };
    await navigate('/groups', { replace: true, state });
  };
}
