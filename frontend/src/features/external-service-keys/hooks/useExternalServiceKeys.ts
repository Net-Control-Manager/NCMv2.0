import { useQuery } from '@tanstack/react-query';
import { listKeyStatuses } from '../../../api';

export const EXTERNAL_SERVICE_KEYS_QUERY_KEY = ['externalServiceKeys'];

/** Which External Service Keys are set, and when they changed. The API never returns a value. */
export function useExternalServiceKeys() {
  return useQuery({
    queryKey: EXTERNAL_SERVICE_KEYS_QUERY_KEY,
    queryFn: async ({ signal }) => (await listKeyStatuses({ signal })).data,
  });
}
