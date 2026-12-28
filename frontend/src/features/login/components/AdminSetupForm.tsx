import { z } from 'zod';
import type { AdminSetupResponse, CompleteAdminSetupRequest } from '../../../api';
import { Form } from '../../../components/Form';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { adminSetupRules } from '../adminSetupRules';
import { AdminSetupFields } from './AdminSetupFields';

const schema = z.object(adminSetupRules);

export interface AdminSetupFormProps {
  setup: AdminSetupResponse;
  onSubmit: (request: CompleteAdminSetupRequest) => Promise<unknown>;
}

/** For an invited Admin, who chose their password on the page of the invitation link. */
export function AdminSetupForm({ setup, onSubmit }: AdminSetupFormProps) {
  const form = useSchemaForm(schema, { firstName: '', lastName: '', code: '' });

  return (
    <Form form={form} onSubmit={onSubmit} submitLabel="Finish setup">
      <AdminSetupFields setup={setup} autoFocus />
    </Form>
  );
}
