import { Panel } from '../../../components/Panel';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useSession } from '../../../hooks/useSession';
import { useStations } from '../hooks/useStations';
import { ClaimStationForm } from './ClaimStationForm';
import { StationItem } from './StationItem';
import styles from './StationsPanel.module.css';

export function StationsPanel() {
  const { data: session } = useSession();
  const { data: stations, error } = useStations();

  return (
    <Panel
      title="Your Stations"
      description="Connect your callsign, and nobody can use it without logging in to your account. You can have one ham and one GMRS Station."
    >
      <ClaimStationForm />
      {!stations && error && <ProblemMessage error={error} />}
      <div className={styles.stations}>
        {stations?.map((station) => (
          <StationItem
            key={station.id}
            station={station}
            isCurrent={station.callsign === session?.stationCallsign}
          />
        ))}
      </div>
    </Panel>
  );
}
