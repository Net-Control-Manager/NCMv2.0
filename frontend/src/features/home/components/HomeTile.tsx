import type { ComponentProps } from 'react';
import { Link } from 'react-router';
import { ComingLater } from '../../../components/ComingLater';
import { Icon } from '../../../components/Icon';
import styles from './HomeTile.module.css';

interface HomeTileProps {
  icon: ComponentProps<typeof Icon>['name'];
  label: string;
  /** The page it opens. */
  to?: string;
  /** For a tile that opens a dialog. A tile without `to` and `onClick` is for a page that doesn't exist yet. */
  onClick?: () => void;
}

/** One of the large entries on the home page. */
export function HomeTile({ icon, label, to, onClick }: HomeTileProps) {
  const activeTile = [styles.tile, styles.active].join(' ');

  return (
    <li>
      {to && (
        <Link to={to} className={activeTile}>
          <Icon name={icon} size="medium" />
          {label}
        </Link>
      )}
      {onClick && (
        <button type="button" className={activeTile} onClick={onClick}>
          <Icon name={icon} size="medium" />
          {label}
        </button>
      )}
      {!to && !onClick && (
        <div className={styles.tile}>
          <Icon name={icon} size="medium" />
          <ComingLater label={label} isCentered />
        </div>
      )}
    </li>
  );
}
