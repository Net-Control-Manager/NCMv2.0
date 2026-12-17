import * as Switch from '@radix-ui/react-switch';
import { useId } from 'react';
import styles from './ThemeToggle.module.css';
import { useTheme } from './useTheme';

export function ThemeToggle() {
  const { theme, changeTheme } = useTheme();
  const switchId = useId();

  return (
    <div className={styles.toggle}>
      <label htmlFor={switchId}>Night mode</label>
      <Switch.Root
        id={switchId}
        className={styles.track}
        checked={theme === 'night'}
        onCheckedChange={(isNight) => {
          changeTheme(isNight ? 'night' : 'day');
        }}
      >
        <Switch.Thumb className={styles.thumb} />
      </Switch.Root>
    </div>
  );
}
