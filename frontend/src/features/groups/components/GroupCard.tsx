import type { GroupSummaryResponse } from '../../../api';
import { ButtonLink } from '../../../components/ButtonLink';
import { groupSectionPath } from '../groupSections';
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
      <ButtonLink
        variant="secondary"
        to={groupSectionPath(group.id)}
        aria-label={`Manage Group: ${group.name}`}
      >
        Manage Group
      </ButtonLink>
    </li>
  );
}
