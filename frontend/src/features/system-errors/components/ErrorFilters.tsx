import type { SystemErrorSearchRequest } from '../../../api';
import { TableFilter } from '../../../components/TableFilter';
import { ERROR_KINDS } from '../../../lib/errorKinds';

const KIND_OPTIONS = { all: 'All', ...ERROR_KINDS };
const STATUS_OPTIONS = { open: 'Open', solved: 'Solved', all: 'All' };

interface ErrorFiltersProps {
  filters: SystemErrorSearchRequest;
  onChange: (change: Partial<SystemErrorSearchRequest>) => void;
}

export function ErrorFilters({ filters: { kind, isSolved }, onChange }: ErrorFiltersProps) {
  return (
    <>
      <TableFilter
        label="Status"
        options={STATUS_OPTIONS}
        value={isSolved === undefined ? 'all' : isSolved ? 'solved' : 'open'}
        onChange={(status) => {
          onChange({ isSolved: status === 'all' ? undefined : status === 'solved' });
        }}
      />
      <TableFilter
        label="Error"
        options={KIND_OPTIONS}
        value={kind ?? 'all'}
        onChange={(newKind) => {
          onChange({ kind: newKind === 'all' ? undefined : newKind });
        }}
      />
    </>
  );
}
