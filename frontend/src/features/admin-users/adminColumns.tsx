import { createColumnHelper } from '@tanstack/react-table';
import type { AdminResponse } from '../../api';
import { TextField } from '../../components/TextField';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';

const column = createColumnHelper<typeof TABLE_FEATURES, AdminResponse>();

export const ADMIN_COLUMNS = column.columns([
  column.accessor('email', { header: 'Email address' }),
  column.accessor('firstName', {
    header: 'First name',
    meta: {
      editField: (formId) => (
        <TextField form={formId} name="firstName" label="First name" isLabelHidden autoFocus />
      ),
    },
  }),
  column.accessor('lastName', {
    header: 'Last name',
    meta: {
      editField: (formId) => (
        <TextField form={formId} name="lastName" label="Last name" isLabelHidden />
      ),
    },
  }),
  column.accessor('phoneNumber', {
    header: 'Phone number',
    enableSorting: false,
    meta: {
      editField: (formId) => (
        <TextField form={formId} name="phoneNumber" label="Phone number" isLabelHidden type="tel" />
      ),
    },
  }),
  column.accessor('isOwner', {
    header: 'Role',
    enableSorting: false,
    cell: ({ getValue }) => (getValue() ? 'Owner' : 'Admin'),
  }),
  column.accessor('isSetupComplete', {
    header: 'Setup',
    enableSorting: false,
    cell: ({ getValue }) => (getValue() ? 'Complete' : 'Not complete'),
  }),
]);
