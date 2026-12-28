import { ErrorMessage } from '../../../components/ErrorMessage';
import { Page } from '../../../components/Page';
import { useSystemInfo } from '../hooks/useSystemInfo';
import { GuestPanel } from './GuestPanel';
import styles from './SystemInfoPage.module.css';

export function SystemInfoPage() {
  const { data: systemInfo, isError } = useSystemInfo();

  return (
    <Page title="NCM">
      <GuestPanel />
      {systemInfo && <p className={styles.version}>Version {systemInfo.version}</p>}
      {isError && <ErrorMessage>The version could not be loaded.</ErrorMessage>}
    </Page>
  );
}
