import { type GroupFrequencyResponse, removeGroupFrequency } from '../../../api';
import { explainConflict } from '../../../lib/problem';
import { useGroupChange } from '../../../hooks/useGroupChange';

/** Removes a frequency as the page shows it. If someone changed it meanwhile, it stays. */
export function useRemoveFrequency(groupId: string) {
  const { error, ...removal } = useGroupChange(({ id, version }: GroupFrequencyResponse) =>
    removeGroupFrequency({ path: { groupId, frequencyId: id }, query: { version } }),
  );
  return {
    ...removal,
    error: explainConflict(
      error,
      'Another manager changed or moved this frequency first. It was not removed. What is saved now is shown below.',
    ),
  };
}
