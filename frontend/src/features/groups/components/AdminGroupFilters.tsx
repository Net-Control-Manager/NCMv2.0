import type { GroupSearchRequest } from '../../../api';
import { TableFilter } from '../../../components/TableFilter';
import { useUsedGroupTypes } from '../hooks/useUsedGroupTypes';

const STATUSES = { ALL: 'All', ACTIVE: 'Active', DELETED: 'Deleted' };
const MANAGERS = { ALL: 'All', NONE: 'None active', SOME: 'Some active' };

interface AdminGroupFiltersProps {
  filters: GroupSearchRequest;
  onChange: (change: Partial<GroupSearchRequest>) => void;
}

/** The filters of the list of all Groups (spec A3.7 AC1). */
export function AdminGroupFilters({ filters, onChange }: AdminGroupFiltersProps) {
  const { groupType, isDeleted, isWithoutActiveManager } = filters;
  const { data: types = [] } = useUsedGroupTypes();
  // The chosen one too: the last Group with it may have got another type meanwhile.
  const names = [...new Set([...types, ...(groupType ? [groupType] : [])])];

  return (
    <>
      <TableFilter
        label="Group Type"
        // No Group Type has an empty name.
        options={{ '': 'All', ...Object.fromEntries(names.map((name) => [name, name])) }}
        value={groupType ?? ''}
        onChange={(name) => {
          onChange({ groupType: name || undefined });
        }}
      />
      <TableFilter
        label="Status"
        options={STATUSES}
        value={optionFor(isDeleted, 'DELETED', 'ACTIVE')}
        onChange={(status) => {
          onChange({ isDeleted: status === 'ALL' ? undefined : status === 'DELETED' });
        }}
      />
      <TableFilter
        label="Managers"
        options={MANAGERS}
        value={optionFor(isWithoutActiveManager, 'NONE', 'SOME')}
        onChange={(managers) => {
          onChange({
            isWithoutActiveManager: managers === 'ALL' ? undefined : managers === 'NONE',
          });
        }}
      />
    </>
  );
}

/** Without a filter, both are shown. */
function optionFor<Yes extends string, No extends string>(
  filter: boolean | undefined,
  yes: Yes,
  no: No,
) {
  if (filter === undefined) return 'ALL';
  return filter ? yes : no;
}
