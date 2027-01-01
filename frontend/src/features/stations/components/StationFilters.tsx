import type { StationSearchRequest } from '../../../api';
import { TableFilter } from '../../../components/TableFilter';
import { KIND_LABELS, STATUS_LABELS } from '../stationTexts';

const ALL = { ALL: 'All' };
const LOCATIONS = { ...ALL, KNOWN: 'Known', MISSING: 'Missing' };

interface StationFiltersProps {
  filters: StationSearchRequest;
  onChange: (change: Partial<StationSearchRequest>) => void;
}

export function StationFilters({ filters, onChange }: StationFiltersProps) {
  return (
    <>
      <TableFilter
        label="Kind"
        options={{ ...ALL, ...KIND_LABELS }}
        value={filters.kind ?? 'ALL'}
        onChange={(kind) => {
          onChange({ kind: kind === 'ALL' ? undefined : kind });
        }}
      />
      <TableFilter
        label="Status"
        options={{ ...ALL, ...STATUS_LABELS }}
        value={filters.status ?? 'ALL'}
        onChange={(status) => {
          onChange({ status: status === 'ALL' ? undefined : status });
        }}
      />
      <TableFilter
        label="Location"
        options={LOCATIONS}
        value={locationOption(filters.isLocationMissing)}
        onChange={(location) => {
          onChange({ isLocationMissing: location === 'ALL' ? undefined : location === 'MISSING' });
        }}
      />
    </>
  );
}

function locationOption(isLocationMissing: boolean | undefined): keyof typeof LOCATIONS {
  if (isLocationMissing === undefined) return 'ALL';
  return isLocationMissing ? 'MISSING' : 'KNOWN';
}
