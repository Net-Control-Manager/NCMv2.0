import { type FieldValues, type UseFormReturn, useWatch } from 'react-hook-form';
import type { EmailBody } from '../../../api';
import { EmailFrame } from '../../../components/EmailFrame';
import { ErrorMessage } from '../../../components/ErrorMessage';
import { LongText } from '../../../components/LongText';
import { problemText } from '../../../lib/problem';
import { useEmailPreview } from '../hooks/useEmailPreview';
import styles from './EmailPreview.module.css';

interface EmailPreviewProps<Values extends FieldValues> {
  form: UseFormReturn<Values>;
  renderDraft: (values: Values) => Promise<EmailBody>;
}

/** What was typed, as an email with sample values. A mistake leaves the last email in the frame. */
export function EmailPreview<Values extends FieldValues>({
  form,
  renderDraft,
}: EmailPreviewProps<Values>) {
  const draft = useWatch({ control: form.control, compute: (values: Values) => values });
  const { data: email, error } = useEmailPreview(draft, renderDraft);

  return (
    <section className={styles.preview} aria-label="Preview">
      <h2 className={styles.heading}>Preview with sample values</h2>
      {email && <p className={styles.subject}>Subject: {email.subject}</p>}
      {error && <ErrorMessage>{problemText(error)}</ErrorMessage>}
      <EmailFrame title="Rendered email" html={email?.htmlBody} />
      {email && (
        <>
          <h3 className={styles.heading}>Plain text</h3>
          <LongText>{email.textBody}</LongText>
        </>
      )}
    </section>
  );
}
