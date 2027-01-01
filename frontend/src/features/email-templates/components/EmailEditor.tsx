import { type ReactNode, useState } from 'react';
import type { FieldValues, UseFormReturn } from 'react-hook-form';
import type { EmailBody } from '../../../api';
import { ButtonLink } from '../../../components/ButtonLink';
import { Form } from '../../../components/Form';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { StatusMessage } from '../../../components/StatusMessage';
import { useEmailEditor } from '../hooks/useEmailEditor';
import styles from './EmailEditor.module.css';
import { EmailPreview } from './EmailPreview';
import { LeaveEditorDialog } from './LeaveEditorDialog';
import { type EditorView, ViewSwitch } from './ViewSwitch';

interface EmailEditorProps<Values extends FieldValues> {
  form: UseFormReturn<Values>;
  description: string;
  /** How to write each value that the text can show. */
  placeholders: string[];
  renderDraft: (values: Values) => Promise<EmailBody>;
  /** Returns the saved values, with their new version. */
  saveDraft: (values: Values) => Promise<Values>;
  /** The fields. */
  children: ReactNode;
}

/** The text on the left and the rendered email on the right. A phone shows one of them. */
export function EmailEditor<Values extends FieldValues>({
  form,
  description,
  placeholders,
  renderDraft,
  saveDraft,
  children,
}: EmailEditorProps<Values>) {
  const [view, setView] = useState<EditorView>('text');
  const { save, isSaved, isChanged, recentLoginDialog } = useEmailEditor(form, saveDraft);

  return (
    <div className={styles.editor} data-view={view}>
      <div className={styles.intro}>
        <p className={styles.description}>{description}</p>
        <p className={styles.description}>
          {placeholders.length > 0
            ? `Values you can use: ${placeholders.join(', ')}`
            : 'This email has no values.'}
        </p>
        <ButtonLink variant="secondary" to="/admin/config/emails">
          All templates
        </ButtonLink>
      </div>
      <div className={styles.switch}>
        <ViewSwitch view={view} onChange={setView} />
      </div>
      <div className={styles.text}>
        <Form form={form} onSubmit={save} submitLabel="Save" isWide>
          {children}
        </Form>
        <StatusMessage>{isSaved && 'Saved.'}</StatusMessage>
      </div>
      <div className={styles.preview}>
        <EmailPreview form={form} renderDraft={renderDraft} />
      </div>
      <LeaveEditorDialog isChanged={isChanged} />
      <RecentLoginDialog {...recentLoginDialog} />
    </div>
  );
}
