import type { ComponentProps } from 'react';
import styles from './BarActions.module.css';

/** A row of large entries with an icon each. Its children are `BarAction`s. */
export function BarActions(listProps: Omit<ComponentProps<'ul'>, 'className'>) {
  return <ul {...listProps} className={styles.list} />;
}
