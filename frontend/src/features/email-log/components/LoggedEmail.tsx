import { EmailFrame } from '../../../components/EmailFrame';
import { LongText } from '../../../components/LongText';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useLoggedEmail } from '../hooks/useLoggedEmail';
import { EmailFacts } from './EmailFacts';
import styles from './LoggedEmail.module.css';

export function LoggedEmail({ id }: { id: string }) {
  const { data: email, error } = useLoggedEmail(id);

  if (error) return <ProblemMessage error={error} />;
  if (!email) return <p>Loading…</p>;
  return (
    <div className={styles.email}>
      <EmailFacts email={email} />
      {email.htmlBody && <EmailFrame title="The email" html={email.htmlBody} />}
      {email.textBody && (
        <section>
          <h3 className={styles.heading}>Plain text</h3>
          <LongText>{email.textBody}</LongText>
        </section>
      )}
    </div>
  );
}
