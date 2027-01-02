import type { GroupFrequencyResponse } from '../../../api';
import { explainConflict } from '../../../lib/problem';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useGroupChange } from '../../../hooks/useGroupChange';

/** Removes a frequency as the page shows it. If someone changed it meanwhile, it stays. */
export function useRemoveFrequency(groupId: string) {
  const { endpoints } = useGroupAccess();
  const { error, ...removal } = useGroupChange(({ id, version }: GroupFrequencyResponse) =>
    endpoints.removeFrequency({ path: { groupId, frequencyId: id }, query: { version } }),
  );
  return {
    ...removal,
    error: explainConflict(
      error,
      'Someone else changed or moved this frequency first. It was not removed. What is saved now is shown below.',
    ),
  };
}
