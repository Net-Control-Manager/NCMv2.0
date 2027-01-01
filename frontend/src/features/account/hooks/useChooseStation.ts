import { useMutation } from '@tanstack/react-query';
import { chooseStation } from '../../../api';
import { useStationsChanged } from './useStationsChanged';

/** Switches which of their two Stations the User acts as. */
export function useChooseStation() {
  const stationsChanged = useStationsChanged();
  return useMutation({
    mutationFn: (stationId: number) => chooseStation({ body: { stationId } }),
    onSuccess: stationsChanged,
  });
}
