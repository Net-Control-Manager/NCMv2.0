import { useMutation, useQueryClient } from '@tanstack/react-query';
import { changeGroupLogo } from '../api';
import { GROUPS_QUERY_KEY } from './useGroups';

interface NewLogo {
  groupId: string;
  logo: File;
}

export function useChangeGroupLogo() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ groupId, logo }: NewLogo) => changeGroupLogo({ path: { groupId }, body: logo }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: GROUPS_QUERY_KEY });
    },
  });
}
