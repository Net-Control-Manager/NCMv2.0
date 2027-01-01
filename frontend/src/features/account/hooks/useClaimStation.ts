import { useMutation } from '@tanstack/react-query';
import { claimStation, type ClaimStationRequest } from '../../../api';
import { useStationsChanged } from './useStationsChanged';

export function useClaimStation() {
  const stationsChanged = useStationsChanged();
  return useMutation({
    mutationFn: async (body: ClaimStationRequest) => (await claimStation({ body })).data,
    onSuccess: stationsChanged,
  });
}
