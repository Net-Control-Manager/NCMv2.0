import { z } from 'zod';
import type { EnterSecondFactorData } from '../api';
import { useEnterSecondFactor } from '../hooks/useEnterSecondFactor';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { codeRule } from '../lib/formRules';
import { EmailCodeField } from './EmailCodeField';
import { Form } from './Form';
import { RecoveryCodeField } from './RecoveryCodeField';
import { TotpCodeField } from './TotpCodeField';

const schema = z.object({ code: codeRule });

const CODE_FIELDS = {
  TOTP: <TotpCodeField autoFocus />,
  RECOVERY_CODE: <RecoveryCodeField />,
  EMAIL: <EmailCodeField />,
};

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
      {CODE_FIELDS[method]}
    </Form>
  );
}
