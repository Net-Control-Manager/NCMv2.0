import type { DashboardResponse } from '../../../api';
import { NumberCard } from './NumberCard';
import { NumberSection } from './NumberSection';

/** How much NCM is used. */
export function UsageNumbers({ dashboard }: { dashboard: DashboardResponse }) {
  return (
    <NumberSection title="Use of NCM">
      <NumberCard
        label="Users"
        value={dashboard.users}
        note={describeNew(dashboard.newUsers)}
        to="/admin/users"
      />
      <NumberCard
        label="Active Stations"
        value={dashboard.activeStations}
        note={describeNew(dashboard.newActiveStations)}
        to="/admin/stations"
      />
      <NumberCard
        label="Callsign sign-ins"
        value={dashboard.stationSignIns}
        note={describeNew(dashboard.newStationSignIns)}
        to="/admin/stations/sign-ins"
      />
      <NumberCard
        label="Sent emails"
        value={dashboard.emailsSent}
        note="In the last 7 days"
        to="/admin/logs/email"
      />
    </NumberSection>
  );
}

function describeNew(count: number) {
  return `${count.toLocaleString()} new in the last 7 days`;
}
