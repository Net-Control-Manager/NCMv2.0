import { z } from 'zod';
import { changePhoneNumber } from '../../../api';
import { Form } from '../../../components/Form';
import { Panel } from '../../../components/Panel';
import { StatusMessage } from '../../../components/StatusMessage';
import { TextField } from '../../../components/TextField';
import { useAccountChange } from '../../../hooks/useAccountChange';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { phoneNumberRule } from '../../../lib/formRules';

const schema = z.object({ phoneNumber: phoneNumberRule });

export function PhoneNumberPanel({ phoneNumber }: { phoneNumber: string }) {
  const form = useSchemaForm(schema, { phoneNumber });
  const { mutateAsync: save, isSuccess } = useAccountChange((newNumber: string) =>
    // The API removes the number if there is none in the request.
    changePhoneNumber({ body: { phoneNumber: newNumber || undefined } }),
  );

  async function submit(values: z.infer<typeof schema>) {
    await save(values.phoneNumber);
    form.setFocus('phoneNumber');
  }

  return (
    <Panel title="Phone number" description="Optional.">
      <StatusMessage>
        {isSuccess &&
          (phoneNumber ? 'Your phone number is saved.' : 'Your phone number is removed.')}
      </StatusMessage>
      <Form form={form} onSubmit={submit} submitLabel="Save">
        <TextField
          name="phoneNumber"
          label="Phone number"
          hint="Leave it empty to remove it."
          type="tel"
          autoComplete="tel"
        />
      </Form>
    </Panel>
  );
}
