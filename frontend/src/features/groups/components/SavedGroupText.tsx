import type { GroupTextResponse } from '../../../api';
import { RichText } from '../../../components/RichText';
import styles from './SavedGroupText.module.css';

/** What another manager saved meanwhile, to compare it with what is typed. */
export function SavedGroupText({ saved: { name, text } }: { saved: GroupTextResponse }) {
  return (
    <div className={styles.saved}>
      <p className={styles.title}>Saved now: “{name}”</p>
      <div className={styles.text}>
        <RichText html={text} label={`Saved text of “${name}”`} />
      </div>
    </div>
  );
}
