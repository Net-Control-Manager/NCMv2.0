import type { ComponentProps } from 'react';
import { Link, type To } from 'react-router';
import { Icon } from './Icon';
import styles from './BarAction.module.css';

type BarActionProps = {
  icon: ComponentProps<typeof Icon>['name'];
  label: string;
} & (
  | { /** Opens a dialog. */ onClick: () => void }
  | { /** The address of a section. */ to: To; isCurrent: boolean }
);

/** One entry of `BarActions`: a button for a dialog, or a link to a section. */
export function BarAction({ icon, label, ...target }: BarActionProps) {
  const content = (
    <>
      <Icon name={icon} size="medium" />
      {label}
    </>
  );

  return (
    <li className={styles.item}>
      {'to' in target ? (
        <Link
          to={target.to}
          aria-current={target.isCurrent ? 'true' : undefined}
          className={[styles.action, target.isCurrent && styles.current].filter(Boolean).join(' ')}
        >
          {content}
        </Link>
      ) : (
        <button
          type="button"
          aria-haspopup="dialog"
          className={styles.action}
          onClick={target.onClick}
        >
          {content}
        </button>
      )}
    </li>
  );
}
