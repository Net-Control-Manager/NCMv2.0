import type { UserSearchRequest } from '../../../api';
import { TableFilter } from '../../../components/TableFilter';

const OPTIONS = { ALL: 'All', ACTIVE: 'Active', SUSPENDED: 'Suspended', DELETED: 'Deleted' };

interface StatusFilterProps {
  /** Undefined for all Users. */
  status: UserSearchRequest['status'];
  onChange: (change: Pick<UserSearchRequest, 'status'>) => void;
}

export function StatusFilter({ status, onChange }: StatusFilterProps) {
  return (
    <TableFilter
      label="Status"
      options={OPTIONS}
      value={status ?? 'ALL'}
      onChange={(value) => {
        onChange({ status: value === 'ALL' ? undefined : value });
      }}
    />
  );
}
