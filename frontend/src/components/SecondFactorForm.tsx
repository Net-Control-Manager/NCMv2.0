import { z } from 'zod';
import type { EnterSecondFactorData } from '../api';
import { useEnterSecondFactor } from '../hooks/useEnterSecondFactor';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { Form } from './Form';
import { TextField } from './TextField';
import { TotpCodeField } from './TotpCodeField';

const schema = z.object({ code: z.string().trim().min(1, 'Enter a code.') });

interface SecondFactorFormProps {
  method: EnterSecondFactorData['body']['method'];
  onAccepted?: () => void;
}

export function SecondFactorForm({ method, onAccepted }: SecondFactorFormProps) {
  const form = useSchemaForm(schema, { code: '' });
  const { mutateAsync: enterCode } = useEnterSecondFactor();

  return (
    <Form
      form={form}
      onSubmit={({ code }) => enterCode({ method, code }).then(onAccepted)}
      submitLabel="Continue"
    >
      {method === 'TOTP' ? (
        <TotpCodeField autoFocus />
      ) : (
        <TextField
          name="code"
          label="Recovery code"
          hint="One of the codes you saved during setup. Each works once."
          autoComplete="off"
          autoCapitalize="characters"
          spellCheck={false}
          autoFocus
        />
      )}
    </Form>
  );
}
