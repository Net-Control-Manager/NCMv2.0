import { NetActionBar } from './NetActionBar';
import styles from './NetConsolePage.module.css';
import { NetControls } from './NetControls';
import { NetDialogs } from './NetDialogs';
import { NetSections } from './NetSections';
import { NetTitleBar } from './NetTitleBar';

/** The page of one net, after design/ncm-dashboard-mockup (spec A2B.1). Until M.A4 it shows made-up data. */
export function NetConsolePage() {
  return (
    <main>
      <NetTitleBar />
      <div className={styles.content}>
        <NetActionBar />
        <NetControls />
        <NetSections />
      </div>
      <NetDialogs />
    </main>
  );
}
