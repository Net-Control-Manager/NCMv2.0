import type { ComponentProps } from 'react';
import styles from './Button.module.css';

interface ButtonProps extends Omit<ComponentProps<'button'>, 'className'> {
  /**
   * `danger` is for actions that someone can't undo themselves, such as deleting their account.
   * `link` looks like a link, for a name that opens something.
   */
  variant?: 'primary' | 'secondary' | 'danger' | 'link';
  /**
   * While the button's own action runs. Looks and acts like `disabled`, but keeps the focus, so a
   * dialog that the action opens can give the focus back.
   */
  isBusy?: boolean;
  /** Looks and acts like `disabled`, but keeps the focus, such as "up" for the first row. */
  isUnavailable?: boolean;
}

export function Button({
  variant = 'primary',
  type = 'button',
  isBusy = false,
  isUnavailable = false,
  onClick,
  ...buttonProps
}: ButtonProps) {
  const isInactive = isBusy || isUnavailable;
  const className = [styles.button, styles[variant], isBusy && styles.busy]
    .filter(Boolean)
    .join(' ');
  return (
    <button
      type={type}
      className={className}
      aria-disabled={isInactive || undefined}
      onClick={isInactive ? undefined : onClick}
      {...buttonProps}
    />
  );
}
