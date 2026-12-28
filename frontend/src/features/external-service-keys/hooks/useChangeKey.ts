import { useMutation, useQueryClient } from '@tanstack/react-query';
import { type ExternalServiceKeyStatusResponse, updateKey } from '../../../api';
import { EXTERNAL_SERVICE_KEYS_QUERY_KEY } from './useExternalServiceKeys';

/** Returns a function that sends a new value for this External Service Key. */
export function useChangeKey(name: ExternalServiceKeyStatusResponse['name']) {
  const queryClient = useQueryClient();
  const { mutateAsync, reset } = useMutation({
    mutationFn: (value: string) => updateKey({ path: { name }, body: { value } }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: EXTERNAL_SERVICE_KEYS_QUERY_KEY }),
  });

  // Without the reset, the value would stay in memory for as long as the page is open.
  return (value: string) => mutateAsync(value).finally(reset);
}
