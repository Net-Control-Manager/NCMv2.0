import type { AdminSearchRequest } from '../../../api';
import { TableFilter } from '../../../components/TableFilter';

const OPTIONS = { all: 'All', true: 'Complete', false: 'Not complete' };

interface SetupFilterProps {
  /** Undefined for both kinds of Admins. */
  isSetupComplete: boolean | undefined;
  onChange: (change: Pick<AdminSearchRequest, 'isSetupComplete'>) => void;
}

export function SetupFilter({ isSetupComplete, onChange }: SetupFilterProps) {
  return (
    <TableFilter
      label="Setup"
      options={OPTIONS}
      value={isSetupComplete === undefined ? 'all' : isSetupComplete ? 'true' : 'false'}
      onChange={(value) => {
        onChange({ isSetupComplete: value === 'all' ? undefined : value === 'true' });
      }}
    />
  );
}
