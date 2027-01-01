import { Button } from '../../../components/Button';
import { HiddenText } from '../../../components/HiddenText';
import { Icon } from '../../../components/Icon';
import { Select } from '../../../components/Select';
import { SampleControls } from './SampleControls';
import styles from './StationRefresh.module.css';

const INTERVALS = {
  realTime: 'Real Time',
  '30s': '30 sec.',
  '60s': '60 sec.',
  '10min': '10 min.',
  never: 'No Refresh',
};

export function StationRefresh() {
  return (
    <SampleControls label="Refresh">
      <div className={styles.refresh}>
        <Button variant="secondary">
          <span className={styles.icon}>
            <Icon name="refresh" />
          </span>
          <HiddenText>Refresh Stations</HiddenText>
        </Button>
        <Select aria-label="Refresh interval" options={INTERVALS} />
      </div>
    </SampleControls>
  );
}
