import { useQuery } from '@tanstack/react-query';
import { getEmailLayout } from '../../../api';
import { PORTAL_QUERY_KEY } from '../../../lib/portalQueries';
import { EDITED_QUERY } from '../emailTemplateQueries';

export function useEmailLayout() {
  return useQuery({
    queryKey: [...PORTAL_QUERY_KEY, 'edited-email-layout'],
    queryFn: async ({ signal }) => (await getEmailLayout({ signal })).data,
    ...EDITED_QUERY,
  });
}
