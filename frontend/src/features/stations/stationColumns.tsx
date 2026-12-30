import { createColumnHelper } from '@tanstack/react-table';
import type { ListedStationResponse } from '../../api';
import { TextField } from '../../components/TextField';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';
import { describeLocation, KIND_LABELS, STATUS_LABELS } from './stationTexts';

const column = createColumnHelper<typeof TABLE_FEATURES, ListedStationResponse>();

/** Shown when a name is emptied, because that brings the FCC's name back. */
const LICENSE_NAME = 'As on the license';

export const STATION_COLUMNS = column.columns([
  column.accessor('callsign', { header: 'Callsign' }),
  column.accessor('kind', {
    header: 'Kind',
    enableSorting: false,
    cell: ({ getValue }) => KIND_LABELS[getValue()],
  }),
  column.accessor('firstName', {
    header: 'First name',
    meta: {
      editField: (formId) => (
        <TextField
          form={formId}
          name="firstName"
          label="First name"
          placeholder={LICENSE_NAME}
          isLabelHidden
          autoFocus
        />
      ),
    },
  }),
  column.accessor('lastName', {
    header: 'Last name',
    meta: {
      editField: (formId) => (
        <TextField
          form={formId}
          name="lastName"
          label="Last name"
          placeholder={LICENSE_NAME}
          isLabelHidden
        />
      ),
    },
  }),
  column.accessor('status', {
    header: 'Status',
    enableSorting: false,
    cell: ({ getValue }) => STATUS_LABELS[getValue()],
  }),
  column.accessor('isClaimed', {
    header: 'User',
    enableSorting: false,
    cell: ({ getValue }) => (getValue() ? 'Claimed' : 'None'),
  }),
  column.accessor('isLocationMissing', {
    header: 'Location',
    enableSorting: false,
    cell: ({ row }) => describeLocation(row.original),
  }),
]);
