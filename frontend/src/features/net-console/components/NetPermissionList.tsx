import { type ComponentProps, useId } from 'react';
import { Select } from '../../../components/Select';
import type { NetPermission } from '../sampleNet';
import styles from './NetPermissionList.module.css';

interface NetPermissionListProps {
  title: string;
  permissions: NetPermission[];
  /** What can be chosen here. */
  levels: ComponentProps<typeof Select>['options'];
}

/** One group in the dialog "Net Operators". */
export function NetPermissionList({ title, permissions, levels }: NetPermissionListProps) {
  const titleId = useId();

  return (
    <section aria-labelledby={titleId} className={styles.group}>
      <h3 id={titleId} className={styles.title}>
        {title}
      </h3>
      <ul className={styles.list}>
        {permissions.map(({ id, role, stations, level }) => (
          <li key={id} className={styles.permission}>
            {role && <span className={styles.role}>{role}</span>}
            <div className={styles.stations}>
              {stations.map(({ callsign, name }) => (
                <div key={callsign}>
                  {callsign} - {name}
                </div>
              ))}
            </div>
            <Select
              disabled
              aria-label={`Permission of ${role ?? stations.map(({ callsign }) => callsign).join(', ')}`}
              options={levels}
              defaultValue={level}
            />
          </li>
        ))}
      </ul>
    </section>
  );
}
