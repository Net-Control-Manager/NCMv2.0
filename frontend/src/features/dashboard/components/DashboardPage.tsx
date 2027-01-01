import { AdminPage } from '../../../components/AdminPage';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useDashboard } from '../hooks/useDashboard';
import { AttentionNumbers } from './AttentionNumbers';
import { LicenseData } from './LicenseData';
import { UsageNumbers } from './UsageNumbers';

/** How NCM is doing (spec A2.7 AC19). Numbers about nets come with A4. */
export function DashboardPage() {
  const { data: dashboard, error } = useDashboard();

  return (
    <AdminPage title="Dashboard">
      {error && <ProblemMessage error={error} />}
      {!dashboard && !error && <p role="status">Loading…</p>}
      {dashboard && (
        <>
          <AttentionNumbers dashboard={dashboard} />
          <UsageNumbers dashboard={dashboard} />
          <LicenseData dashboard={dashboard} />
        </>
      )}
    </AdminPage>
  );
}
