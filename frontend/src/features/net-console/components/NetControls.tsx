import { CommandTerminal } from './CommandTerminal';
import styles from './NetControls.module.css';
import { StationCheckIn } from './StationCheckIn';
import { StationRefresh } from './StationRefresh';

/** What an operator needs all the time, above every section. */
export function NetControls() {
  return (
    <div className={styles.controls}>
      <StationCheckIn />
      <CommandTerminal />
      <StationRefresh />
    </div>
  );
}
