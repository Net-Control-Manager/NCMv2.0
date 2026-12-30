import type { DashboardResponse } from '../../../api';
import { SERVICE_KEY_TITLES } from '../../../lib/serviceKeyTitles';
import { NumberCard } from './NumberCard';
import { NumberSection } from './NumberSection';

/** What an Admin may have to do something about. */
export function AttentionNumbers({ dashboard }: { dashboard: DashboardResponse }) {
  const { openErrors, emailsFailed, missingKeys, stationsWithoutLocation } = dashboard;

  return (
    <NumberSection title="Needs attention">
      <NumberCard
        label="Open errors"
        value={openErrors}
        note="Not marked as solved"
        to="/admin/logs/error"
        isProblem={openErrors > 0}
      />
      <NumberCard
        label="Failed emails"
        value={emailsFailed}
        note="In the last 7 days"
        to="/admin/logs/email"
        isProblem={emailsFailed > 0}
      />
      <NumberCard
        label="Missing service keys"
        value={missingKeys.length}
        note={missingKeys.map((key) => SERVICE_KEY_TITLES[key]).join(', ') || 'All keys are set'}
        to="/admin/config/keys"
        isProblem={missingKeys.length > 0}
      />
      <NumberCard
        label="Stations without a location"
        value={stationsWithoutLocation}
        note="Only active ones with a license"
        to="/admin/stations"
        isProblem={stationsWithoutLocation > 0}
      />
    </NumberSection>
  );
}
