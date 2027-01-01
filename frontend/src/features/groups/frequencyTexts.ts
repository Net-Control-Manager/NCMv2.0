import type { GroupFrequencyResponse } from '../../api';

/** For buttons and messages, because several rows can have the same frequency. */
export function frequencyName({ frequency, bandName }: GroupFrequencyResponse) {
  return `${frequency} (${bandName})`;
}

/** Everything about a frequency in one line. */
export function frequencyText(saved: GroupFrequencyResponse) {
  const backup = saved.backupFrequency ? `backup ${saved.backupFrequency}` : 'no backup';
  return `${frequencyName(saved)}, ${backup}`;
}
