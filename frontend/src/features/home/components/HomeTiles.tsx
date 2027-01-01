import { AccountTile } from './AccountTile';
import { HomeTile } from './HomeTile';
import styles from './HomeTiles.module.css';

export function HomeTiles() {
  return (
    <ul className={styles.tiles}>
      <HomeTile icon="plus" label="Start a New Net" />
      <HomeTile icon="search" label="Find a Net by Number" />
      <HomeTile icon="help" label="How to Use NCM" />
      <AccountTile />
    </ul>
  );
}
