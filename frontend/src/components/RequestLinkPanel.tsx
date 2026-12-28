import { type ReactNode, useState } from 'react';
import { z } from 'zod';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { emailRule } from '../lib/formRules';
import { Button } from './Button';
import { ButtonRow } from './ButtonRow';
import { EmailField } from './EmailField';
import { Form } from './Form';
import { OtherActions } from './OtherActions';
import { Panel } from './Panel';

const schema = z.object({ email: emailRule });

interface RequestLinkPanelProps {
  title: string;
  description: string;
  requestLink: (body: { email: string }) => Promise<unknown>;
  /** What happens next. It must not claim to know whether the address has an account. */
  describeSent: (email: string) => string;
  /** Links to other pages. */
  children: ReactNode;
}

/** Asks for an email address and has a one-use link sent to it. */
export function RequestLinkPanel({
  title,
  description,
  requestLink,
  describeSent,
  children,
}: RequestLinkPanelProps) {
  const form = useSchemaForm(schema, { email: '' });
  const [sentTo, setSentTo] = useState<string>();

  if (sentTo) {
    return (
      <Panel
        title="Check your email"
        description={`${describeSent(sentTo)} If it doesn't arrive within a few minutes, look in your spam folder or ask again.`}
      >
        <ButtonRow>
          <Button
            variant="secondary"
            autoFocus
            onClick={() => {
              setSentTo(undefined);
            }}
          >
            Ask again
          </Button>
        </ButtonRow>
      </Panel>
    );
  }
  return (
    <Panel title={title} description={description}>
      <Form
        form={form}
        onSubmit={async ({ email }) => {
          await requestLink({ email });
          setSentTo(email);
        }}
        submitLabel="Send link"
      >
        <EmailField />
      </Form>
      <OtherActions>{children}</OtherActions>
    </Panel>
  );
}
