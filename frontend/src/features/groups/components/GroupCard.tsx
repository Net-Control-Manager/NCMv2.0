import type { GroupSummaryResponse } from '../../../api';
import { ComingLater } from '../../../components/ComingLater';
import styles from './GroupCard.module.css';
import { GroupLogo } from './GroupLogo';

export function GroupCard({ group }: { group: GroupSummaryResponse }) {
  return (
    <li className={styles.card}>
      <div className={styles.group}>
        <GroupLogo group={group} />
        <div className={styles.names}>
          <h2 className={styles.name}>{group.name}</h2>
          <p className={styles.callsign}>{group.callsign}</p>
        </div>
      </div>
      <ComingLater label="Manage Group" />
    </li>
  );
}
