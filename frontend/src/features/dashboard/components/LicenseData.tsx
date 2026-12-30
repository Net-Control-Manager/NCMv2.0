import type { DashboardResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Panel } from '../../../components/Panel';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { StatusMessage } from '../../../components/StatusMessage';
import { useStartLicenseImport } from '../hooks/useStartLicenseImport';
import { LicenseFileAge } from './LicenseFileAge';

/** How old NCM's copy of the FCC licenses is, with a button to renew it. */
export function LicenseData({ dashboard }: { dashboard: DashboardResponse }) {
  const { mutate, isPending, isSuccess, error } = useStartLicenseImport();

  return (
    <Panel title="FCC licenses" description="NCM imports the FCC's new files every week.">
      <LicenseFileAge label="Amateur" fileDate={dashboard.amateurFileDate} />
      <LicenseFileAge label="GMRS" fileDate={dashboard.gmrsFileDate} />
      <StatusMessage>
        {isSuccess && 'The import has started. It takes several minutes.'}
      </StatusMessage>
      {error && <ProblemMessage error={error} />}
      <ButtonRow>
        <Button
          variant="secondary"
          isBusy={isPending}
          onClick={() => {
            mutate();
          }}
        >
          Import now
        </Button>
      </ButtonRow>
    </Panel>
  );
}
