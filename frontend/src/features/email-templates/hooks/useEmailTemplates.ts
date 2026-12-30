import { keepPreviousData, useQuery } from '@tanstack/react-query';
import {
  type EmailTemplateSearchRequest,
  searchEmailTemplates,
  type SearchEmailTemplatesData,
} from '../../../api';
import { EMAIL_TEMPLATES_QUERY_KEY } from '../emailTemplateQueries';

export function useEmailTemplates(
  body: EmailTemplateSearchRequest,
  query: SearchEmailTemplatesData['query'],
) {
  return useQuery({
    queryKey: [...EMAIL_TEMPLATES_QUERY_KEY, body, query],
    queryFn: async ({ signal }) => (await searchEmailTemplates({ body, query, signal })).data,
    // The shared table needs an ID for each row.
    select: ({ content, page }) => ({
      content: content.map((template) => ({ ...template, id: template.templateKey })),
      page,
    }),
    placeholderData: keepPreviousData,
  });
}
