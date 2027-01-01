import { useMutation } from '@tanstack/react-query';
import { stopImpersonation } from '../api';
import { Button } from '../components/Button';
import { ErrorMessage } from '../components/ErrorMessage';
import { useImpersonation } from '../hooks/useImpersonation';
import { keepFreeWhenScrolling } from '../lib/keepFreeWhenScrolling';
import { loadPage } from '../lib/loadPage';
import styles from './ImpersonationBanner.module.css';

const TIME = new Intl.DateTimeFormat(undefined, { timeStyle: 'short' });

/** On every page while an Admin acts as a User (spec A2.7 AC10). */
export function ImpersonationBanner() {
  const impersonation = useImpersonation();
  const { mutate, isPending, isSuccess, isError } = useMutation({
    mutationFn: () => stopImpersonation(),
    onSuccess: () => {
      loadPage('/admin/users');
    },
  });

  if (!impersonation) return null;
  return (
    <section ref={keepFreeWhenScrolling} aria-label="Acting as a User" className={styles.banner}>
      <p className={styles.text}>
        You are acting as <strong>{impersonation.userEmail}</strong> until{' '}
        {TIME.format(impersonation.endsAt)}. What you change is recorded.
      </p>
      {isError && <ErrorMessage>You are still acting as this User. Try again.</ErrorMessage>}
      <Button
        variant="secondary"
        isBusy={isPending || isSuccess}
        onClick={() => {
          mutate();
        }}
      >
        Stop
      </Button>
    </section>
  );
}
