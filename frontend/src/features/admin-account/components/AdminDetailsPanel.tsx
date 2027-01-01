import type { AdminResponse } from '../../../api';
import { Form } from '../../../components/Form';
import { Panel } from '../../../components/Panel';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { StatusMessage } from '../../../components/StatusMessage';
import { TextField } from '../../../components/TextField';
import {
  type AdminDetails,
  adminDetailsSchema,
  detailsOf,
  useChangeAdminDetails,
} from '../../../hooks/useChangeAdminDetails';
import { useSchemaForm } from '../../../hooks/useSchemaForm';

export function AdminDetailsPanel({ admin }: { admin: AdminResponse }) {
  const form = useSchemaForm(adminDetailsSchema, detailsOf(admin));
  const { mutateAsync: save, data: saved, recentLoginDialog } = useChangeAdminDetails();

  return (
    <Panel title="Name and phone number">
      <StatusMessage>{saved && 'Your changes are saved.'}</StatusMessage>
      <Form
        form={form}
        onSubmit={(details: AdminDetails) => save({ id: admin.id, details })}
        submitLabel="Save"
      >
        <TextField name="firstName" label="First name" autoComplete="given-name" />
        <TextField name="lastName" label="Last name" autoComplete="family-name" />
        <TextField
          name="phoneNumber"
          label="Phone number"
          hint="Optional. Leave it empty to remove it."
          type="tel"
          autoComplete="tel"
        />
      </Form>
      <RecentLoginDialog {...recentLoginDialog} />
    </Panel>
  );
}
