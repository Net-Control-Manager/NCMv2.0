import type { ReactNode } from 'react';
import type { EmailLogResponse } from '../../../api';
import { DateTime } from '../../../components/DateTime';
import { EMAIL_STATUSES } from '../emailStatuses';
import styles from './EmailFacts.module.css';

/** What is known about a logged email, without what is empty. */
export function EmailFacts({ email }: { email: EmailLogResponse }) {
  const facts: [string, ReactNode][] = [
    ['Subject', email.subject],
    ['Status', EMAIL_STATUSES[email.status]],
    ['Reason', email.failureReason],
    ['Time', <DateTime key="time" value={email.createdAt} />],
    ['From', email.sender],
    ['To', email.toAddresses.join(', ')],
    ['Cc', email.ccAddresses.join(', ')],
    ['Bcc', email.bccAddresses.join(', ')],
    ['Reply to', email.replyTo],
    ['Template', email.templateKey],
    ['Attachments', email.attachments.map(({ fileName }) => fileName).join(', ')],
  ];

  return (
    <dl className={styles.facts}>
      {facts
        .filter(([, value]) => value != null && value !== '')
        .map(([name, value]) => (
          <div key={name} className={styles.fact}>
            <dt className={styles.name}>{name}</dt>
            <dd className={styles.value}>{value}</dd>
          </div>
        ))}
    </dl>
  );
}
