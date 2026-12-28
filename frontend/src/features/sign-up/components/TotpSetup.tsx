import { z } from 'zod';
import { AuthenticatorAppSetup } from '../../../components/AuthenticatorAppSetup';
import { Button } from '../../../components/Button';
import { Form } from '../../../components/Form';
import { OtherActions } from '../../../components/OtherActions';
import { TotpCodeField } from '../../../components/TotpCodeField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { codeRule } from '../../../lib/formRules';

const schema = z.object({ code: codeRule });

interface TotpSetupProps {
  onTurnOn: (body: { code: string }) => Promise<unknown>;
  onBack: () => void;
}

export function TotpSetup({ onTurnOn, onBack }: TotpSetupProps) {
  const form = useSchemaForm(schema, { code: '' });

  return (
    <>
      <Form form={form} onSubmit={onTurnOn} submitLabel="Turn on">
        <AuthenticatorAppSetup account="USER" />
        <TotpCodeField />
      </Form>
      <OtherActions>
        <Button variant="secondary" disabled={form.formState.isSubmitting} onClick={onBack}>
          Back
        </Button>
      </OtherActions>
    </>
  );
}
