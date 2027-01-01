import { useQuery } from '@tanstack/react-query';
import { getEmailTemplate } from '../../../api';
import { PORTAL_QUERY_KEY } from '../../../lib/portalQueries';
import { EDITED_QUERY } from '../emailTemplateQueries';

export function useEmailTemplate(templateKey: string) {
  return useQuery({
    queryKey: [...PORTAL_QUERY_KEY, 'edited-email-template', templateKey],
    queryFn: async ({ signal }) => (await getEmailTemplate({ path: { templateKey }, signal })).data,
    ...EDITED_QUERY,
  });
}
