import { z } from 'zod';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { useStartEmailCodes } from '../hooks/useStartEmailCodes';
import { useTurnOnEmailCodes } from '../hooks/useTurnOnEmailCodes';
import { codeRule } from '../lib/formRules';
import { Button } from './Button';
import { EmailCodeField } from './EmailCodeField';
import { Form } from './Form';
import { OtherActions } from './OtherActions';
import { ProblemMessage } from './ProblemMessage';
import { RecentLoginDialog } from './RecentLoginDialog';

const schema = z.object({ code: codeRule });

interface EmailCodesSetupProps {
  onTurnedOn: () => void;
  backLabel: string;
  onBack: () => void;
}

/** Asks for the code that turns on email codes. The first one is already sent when this opens. */
export function EmailCodesSetup({ onTurnedOn, backLabel, onBack }: EmailCodesSetupProps) {
  const form = useSchemaForm(schema, { code: '' });
  const newCode = useStartEmailCodes();
  const { mutateAsync: turnOn, recentLoginDialog } = useTurnOnEmailCodes();

  async function submit(body: z.infer<typeof schema>) {
    if (await turnOn(body)) onTurnedOn();
  }

  function sendAgain() {
    newCode.mutate(undefined, {
      onSuccess: () => {
        form.resetField('code');
        form.setFocus('code');
      },
    });
  }

  return (
    <>
      <Form form={form} onSubmit={submit} submitLabel="Turn on">
        <EmailCodeField />
      </Form>
      {newCode.error && <ProblemMessage error={newCode.error} />}
      <OtherActions>
        <Button variant="secondary" disabled={newCode.isPending} onClick={sendAgain}>
          Send a new code
        </Button>
        <Button variant="secondary" onClick={onBack}>
          {backLabel}
        </Button>
      </OtherActions>
      <RecentLoginDialog {...recentLoginDialog} />
      <RecentLoginDialog {...newCode.recentLoginDialog} />
    </>
  );
}
