import { useSystemInfo } from '../hooks/useSystemInfo';
import styles from './SystemInfoPage.module.css';

export function SystemInfoPage() {
  const { data: systemInfo, isError } = useSystemInfo();

  return (
    <main className={styles.page}>
      <h1 className={styles.title}>NCM</h1>
      {systemInfo && <p className={styles.version}>Version {systemInfo.version}</p>}
      {isError && (
        <p role="alert" className={styles.error}>
          The version could not be loaded.
        </p>
      )}
    </main>
  );
}
