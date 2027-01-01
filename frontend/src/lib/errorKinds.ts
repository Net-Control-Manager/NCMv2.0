import type { SystemErrorSummaryResponse } from '../api';

export const ERROR_KINDS: Record<SystemErrorSummaryResponse['kind'], string> = {
  ADDRESS_LOOKUP_FAILED: 'Address lookup failed',
  LICENSE_UNUSABLE: 'License unusable',
  STATION_UPDATE_FAILED: 'Station update failed',
  LICENSE_IMPORT_FAILED: 'License import failed',
  EMAIL_FAILED: 'Email failed',
  UNEXPECTED_ERROR: 'Unexpected error',
};
