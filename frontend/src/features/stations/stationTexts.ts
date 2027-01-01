import type { ListedStationResponse, StationSearchRequest } from '../../api';

type Kind = NonNullable<StationSearchRequest['kind']>;
type Status = NonNullable<StationSearchRequest['status']>;

export const KIND_LABELS: Record<Kind, string> = {
  HAM: 'Ham',
  GMRS: 'GMRS',
  TEMPORARY: 'Temporary',
};

export const STATUS_LABELS: Record<Status, string> = {
  ACTIVE: 'Active',
  DEACTIVATED: 'Deactivated',
  REPLACED: 'Replaced',
};

/** A temporary Station never has a location, so nothing is missing. */
export function describeLocation({ kind, isLocationMissing }: ListedStationResponse) {
  if (kind === 'TEMPORARY') return 'None';
  return isLocationMissing ? 'Missing' : 'Known';
}
