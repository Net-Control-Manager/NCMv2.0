import { useId, useState } from 'react';
import { z } from 'zod';
import type { ExternalServiceKeyStatusResponse } from '../../../api';
import { Form } from '../../../components/Form';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { TextField } from '../../../components/TextField';
import { useRecentLogin } from '../../../hooks/useRecentLogin';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { useChangeKey } from '../hooks/useChangeKey';
import styles from './ExternalServiceKeyRow.module.css';
import { KeyStatus } from './KeyStatus';

const KEY_TEXTS = {
  SMTP2GO_API_KEY: {
    title: 'SMTP2Go API key',
    description: 'NCM sends its emails with this key.',
  },
  SMTP2GO_SENDER_ADDRESS: {
    title: 'SMTP2Go sender address',
    description: 'The address that emails from NCM come from.',
  },
  TOMTOM_API_KEY: {
    title: 'TomTom API key',
    description: 'NCM finds street addresses and cross streets with this key.',
  },
  WHAT3WORDS_API_KEY: {
    title: 'what3words API key',
    description: 'NCM converts what3words addresses with this key.',
  },
};

const schema = z.object({ value: z.string().trim().min(1, 'Enter the new value.') });

export function ExternalServiceKeyRow({ name, updatedAt }: ExternalServiceKeyStatusResponse) {
  const { title, description } = KEY_TEXTS[name];
  const titleId = useId();
  const form = useSchemaForm(schema, { value: '' });
  const [isJustSaved, setIsJustSaved] = useState(false);
  const changeKey = useChangeKey(name);
  const { runWithRecentLogin, recentLoginDialog } = useRecentLogin();

  async function save({ value }: z.infer<typeof schema>) {
    setIsJustSaved(false);
    const isSaved = !!(await runWithRecentLogin(() => changeKey(value)));
    if (isSaved) form.resetField('value');
    setIsJustSaved(isSaved);
    // The dialog and the disabled button both lose the focus.
    form.setFocus('value');
  }

  return (
    <section className={styles.row} aria-labelledby={titleId}>
      <div>
        <h2 id={titleId} className={styles.title}>
          {title}
        </h2>
        <p className={styles.description}>{description}</p>
        <KeyStatus updatedAt={updatedAt} isJustSaved={isJustSaved} />
      </div>
      <Form form={form} onSubmit={save} submitLabel="Save">
        <TextField
          name="value"
          label="New value"
          hint="You can't see a saved value again, only replace it."
          isMasked
        />
      </Form>
      <RecentLoginDialog {...recentLoginDialog} />
    </section>
  );
}
