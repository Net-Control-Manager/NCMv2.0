import type { ReactNode, Ref } from 'react';
import type { GroupFrequencyResponse } from '../../../api';
import { RowListItem } from './RowListItem';

interface FrequencyItemProps {
  ref?: Ref<HTMLLIElement>;
  frequency: GroupFrequencyResponse;
  /** Shown in place of everything else. */
  editor?: ReactNode;
  /** The buttons, if something can be done with it. */
  children?: ReactNode;
}

/** The row of one frequency of a Group. */
export function FrequencyItem({ frequency, children, ...rowProps }: FrequencyItemProps) {
  const { bandName, backupFrequency } = frequency;

  return (
    <RowListItem {...rowProps} actions={children}>
      <strong>{frequency.frequency}</strong> · {bandName}
      {backupFrequency && ` · Backup: ${backupFrequency}`}
    </RowListItem>
  );
}
