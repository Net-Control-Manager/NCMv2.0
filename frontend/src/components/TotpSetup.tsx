import { z } from 'zod';
import type { TotpSetupResponse } from '../api';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { codeRule } from '../lib/formRules';
import { AuthenticatorAppKey } from './AuthenticatorAppKey';
import { Button } from './Button';
import { Form } from './Form';
import { OtherActions } from './OtherActions';
import { TotpCodeField } from './TotpCodeField';

const schema = z.object({ code: codeRule });

interface TotpSetupProps {
  totpSetup: TotpSetupResponse;
  onTurnOn: (body: { code: string }) => Promise<unknown>;
  backLabel: string;
  onBack: () => void;
}

export function TotpSetup({ totpSetup, onTurnOn, backLabel, onBack }: TotpSetupProps) {
  const form = useSchemaForm(schema, { code: '' });

  return (
    <>
      <Form form={form} onSubmit={onTurnOn} submitLabel="Turn on">
        <AuthenticatorAppKey {...totpSetup} />
        <TotpCodeField />
      </Form>
      <OtherActions>
        <Button variant="secondary" disabled={form.formState.isSubmitting} onClick={onBack}>
          {backLabel}
        </Button>
      </OtherActions>
    </>
  );
}
