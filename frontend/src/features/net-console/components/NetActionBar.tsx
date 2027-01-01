import styles from './NetActionBar.module.css';
import { NetClock } from './NetClock';
import { NetDialogButtons } from './NetDialogButtons';
import { NetSectionLinks } from './NetSectionLinks';

export function NetActionBar() {
  return (
    <div className={styles.bar}>
      <NetDialogButtons />
      <NetClock />
      <NetSectionLinks />
    </div>
  );
}
