import { keepPreviousData, useQuery } from '@tanstack/react-query';
import type { EmailBody } from '../../../api';
import { PORTAL_QUERY_KEY } from '../../../lib/portalQueries';
import { useSettledValue } from './useSettledValue';

/** The draft as an email, rendered by the API a moment after the last key press. */
export function useEmailPreview<Draft>(
  draft: Draft,
  renderDraft: (draft: Draft) => Promise<EmailBody>,
) {
  const settledDraft = useSettledValue(draft);
  return useQuery({
    queryKey: [...PORTAL_QUERY_KEY, 'email-preview', settledDraft],
    queryFn: () => renderDraft(settledDraft),
    placeholderData: keepPreviousData,
    gcTime: 0,
  });
}
