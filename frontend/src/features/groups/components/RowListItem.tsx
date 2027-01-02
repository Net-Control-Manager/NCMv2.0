import type { ReactNode, Ref } from 'react';
import { ButtonRow } from '../../../components/ButtonRow';
import styles from './RowListItem.module.css';

interface RowListItemProps {
  ref?: Ref<HTMLLIElement>;
  /** Shown in place of everything else. */
  editor?: ReactNode;
  /** The buttons, if something can be done with it. */
  actions?: ReactNode;
  children: ReactNode;
}

/** One row of a `RowList`: a text with buttons beside it, or below it on a phone. */
export function RowListItem({ ref, editor, actions, children }: RowListItemProps) {
  return (
    <li ref={ref} className={styles.item}>
      {editor || (
        <div className={styles.row}>
          <p className={styles.text}>{children}</p>
          {actions && <ButtonRow>{actions}</ButtonRow>}
        </div>
      )}
    </li>
  );
}
