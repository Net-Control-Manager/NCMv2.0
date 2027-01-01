import type { GroupSummaryResponse } from '../../../api';
import { Icon } from '../../../components/Icon';
import styles from './GroupLogo.module.css';

/**
 * Only decoration: the name of the Group stands beside it. The server ignores the version, but
 * without it browsers would go on showing a logo that was replaced.
 */
export function GroupLogo({ group }: { group: Pick<GroupSummaryResponse, 'id' | 'logoVersion'> }) {
  return group.logoVersion ? (
    <img
      className={styles.logo}
      src={`/api/v1/groups/${group.id}/logo?version=${group.logoVersion}`}
      alt=""
    />
  ) : (
    <span className={styles.placeholder}>
      <Icon name="netInfo" size="medium" />
    </span>
  );
}
