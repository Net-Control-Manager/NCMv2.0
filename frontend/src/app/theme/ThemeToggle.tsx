import * as Switch from '@radix-ui/react-switch';
import { useId } from 'react';
import { ErrorMessage } from '../../components/ErrorMessage';
import styles from './ThemeToggle.module.css';
import { useTheme } from './useTheme';

export function ThemeToggle() {
  const { theme, changeTheme, isLoading, isSaveFailed } = useTheme();
  const switchId = useId();

  return (
    <div className={styles.toggle}>
      {isSaveFailed && <ErrorMessage>Night mode could not be saved. Try again.</ErrorMessage>}
      <label htmlFor={switchId}>Night mode</label>
      <Switch.Root
        id={switchId}
        className={styles.track}
        checked={theme === 'night'}
        // Until it is known who the visitor is, there is no place to save their choice.
        disabled={isLoading}
        onCheckedChange={(isNight) => {
          changeTheme(isNight ? 'night' : 'day');
        }}
      >
        <Switch.Thumb className={styles.thumb} />
      </Switch.Root>
    </div>
  );
}
