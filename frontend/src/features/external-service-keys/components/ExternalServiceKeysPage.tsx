import { AdminPage } from '../../../components/AdminPage';
import { ErrorMessage } from '../../../components/ErrorMessage';
import { useExternalServiceKeys } from '../hooks/useExternalServiceKeys';
import { ExternalServiceKeyRow } from './ExternalServiceKeyRow';
import styles from './ExternalServiceKeysPage.module.css';

export function ExternalServiceKeysPage() {
  const { data: keys, isPending, isError } = useExternalServiceKeys();

  return (
    <AdminPage title="External Service Keys">
      {isPending && <p role="status">Loading…</p>}
      {isError && <ErrorMessage>The keys could not be loaded.</ErrorMessage>}
      {keys && (
        <div className={styles.keys}>
          {keys.map((key) => (
            <ExternalServiceKeyRow key={key.name} {...key} />
          ))}
        </div>
      )}
    </AdminPage>
  );
}
