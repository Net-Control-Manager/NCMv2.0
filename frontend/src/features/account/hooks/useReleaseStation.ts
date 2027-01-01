import { releaseStation } from '../../../api';
import { useSensitiveAction } from '../../../hooks/useSensitiveAction';
import { useStationsChanged } from './useStationsChanged';

export function useReleaseStation(id: number) {
  const stationsChanged = useStationsChanged();
  return useSensitiveAction(async () => {
    const answer = await releaseStation({ path: { id } });
    await stationsChanged();
    return answer;
  });
}
