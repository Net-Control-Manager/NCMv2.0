import type { GroupFrequencyResponse } from '../../api';

type NamedFrequency = Pick<GroupFrequencyResponse, 'frequency' | 'bandName' | 'backupFrequency'>;

/** For buttons and messages, because several rows can have the same frequency. */
export function frequencyName({ frequency, bandName }: NamedFrequency) {
  return `${frequency} (${bandName})`;
}

/** Everything about a frequency in one line. */
export function frequencyText(saved: NamedFrequency) {
  const backup = saved.backupFrequency ? `backup ${saved.backupFrequency}` : 'no backup';
  return `${frequencyName(saved)}, ${backup}`;
}
