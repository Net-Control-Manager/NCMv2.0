import { z } from 'zod';
import type { EnterSecondFactorData } from '../../../api';
import { Form } from '../../../components/Form';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { useEnterSecondFactor } from '../hooks/useEnterSecondFactor';
import { TotpCodeField } from './TotpCodeField';

const schema = z.object({ code: z.string().trim().min(1, 'Enter a code.') });

export function SecondFactorForm({ method }: Pick<EnterSecondFactorData['body'], 'method'>) {
  const form = useSchemaForm(schema, { code: '' });
  const { mutateAsync: enterCode } = useEnterSecondFactor();

  return (
    <Form form={form} onSubmit={({ code }) => enterCode({ method, code })} submitLabel="Continue">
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
