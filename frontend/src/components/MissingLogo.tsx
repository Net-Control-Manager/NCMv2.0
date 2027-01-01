import { useState } from 'react';
import { useChangeGroupLogo } from '../hooks/useChangeGroupLogo';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { logoSchema } from '../lib/groupRules';
import { ErrorMessage } from './ErrorMessage';
import { Form } from './Form';
import { LogoField } from './LogoField';
import { StatusMessage } from './StatusMessage';

interface MissingLogoProps {
  groupId: string;
  /** Why the logo wasn't saved with the Group. */
  problem: string;
}

/** Lets someone try the logo of a new Group again (spec A3.2 AC8). */
export function MissingLogo({ groupId, problem }: MissingLogoProps) {
  const form = useSchemaForm(logoSchema, {});
  const { mutateAsync: changeLogo, isSuccess } = useChangeGroupLogo();
  const [firstProblem, setFirstProblem] = useState<string | undefined>(problem);

  return (
    <section>
      <StatusMessage>{isSuccess && 'The logo is saved.'}</StatusMessage>
      {!isSuccess && (
        <Form
          form={form}
          onSubmit={({ logo }) => {
            setFirstProblem(undefined);
            return changeLogo({ groupId, logo });
          }}
          submitLabel="Save logo"
          isWide
        >
          {firstProblem && (
            <ErrorMessage>The Group is created, but without its logo. {firstProblem}</ErrorMessage>
          )}
          <LogoField label="Logo" />
        </Form>
      )}
    </section>
  );
}
