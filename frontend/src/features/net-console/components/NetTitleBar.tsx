import { SAMPLE_NET, SAMPLE_NOTICE_ID } from '../sampleNet';
import styles from './NetTitleBar.module.css';

export function NetTitleBar() {
  return (
    <div className={styles.bar}>
      <h1 className={styles.name}>{SAMPLE_NET.name}</h1>
      <p className={styles.number}>Net #{SAMPLE_NET.number}</p>
      <p id={SAMPLE_NOTICE_ID} className={styles.notice}>
        <strong>Sample data.</strong> This net is made up. Nothing here can be changed or saved.
      </p>
    </div>
  );
}
