import type { GroupSummaryResponse } from '../../../api';
import { Icon } from '../../../components/Icon';
import styles from './GroupLogo.module.css';

/** Only decoration: the name of the Group stands beside it. */
export function GroupLogo({ group }: { group: GroupSummaryResponse }) {
  return group.hasLogo ? (
    <img className={styles.logo} src={`/api/v1/groups/${group.id}/logo`} alt="" />
  ) : (
    <span className={styles.placeholder}>
      <Icon name="netInfo" size="medium" />
    </span>
  );
}
