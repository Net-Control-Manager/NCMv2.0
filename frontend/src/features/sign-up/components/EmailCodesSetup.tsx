import { z } from 'zod';
import { Button } from '../../../components/Button';
import { EmailCodeField } from '../../../components/EmailCodeField';
import { Form } from '../../../components/Form';
import { OtherActions } from '../../../components/OtherActions';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { codeRule } from '../../../lib/formRules';
import { useTurnOnEmailCodes } from '../hooks/useTurnOnEmailCodes';

const schema = z.object({ code: codeRule });

interface EmailCodesSetupProps {
  onTurnedOn: () => void;
  onSendAgain: () => void;
  isSending: boolean;
  sendError: unknown;
  onBack: () => void;
}

export function EmailCodesSetup({
  onTurnedOn,
  onSendAgain,
  isSending,
  sendError,
  onBack,
}: EmailCodesSetupProps) {
  const form = useSchemaForm(schema, { code: '' });
  const { mutateAsync: turnOn } = useTurnOnEmailCodes();

  return (
    <>
      <Form form={form} onSubmit={(body) => turnOn(body).then(onTurnedOn)} submitLabel="Turn on">
        <EmailCodeField />
      </Form>
      {!!sendError && <ProblemMessage error={sendError} />}
      <OtherActions>
        <Button variant="secondary" disabled={isSending} onClick={onSendAgain}>
          Send a new code
        </Button>
        <Button variant="secondary" onClick={onBack}>
          Back
        </Button>
      </OtherActions>
    </>
  );
}
