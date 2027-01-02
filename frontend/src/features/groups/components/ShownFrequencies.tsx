import type { GroupFrequencyResponse } from '../../../api';
import { FrequencyItem } from './FrequencyItem';
import { RowList } from './RowList';

/** The frequencies of a Group where they can't be changed. */
export function ShownFrequencies({ frequencies }: { frequencies: GroupFrequencyResponse[] }) {
  if (frequencies.length === 0) return <p>No frequencies yet.</p>;
  return (
    <RowList label="Group frequencies">
      {frequencies.map((frequency) => (
        <FrequencyItem key={frequency.id} frequency={frequency} />
      ))}
    </RowList>
  );
}
