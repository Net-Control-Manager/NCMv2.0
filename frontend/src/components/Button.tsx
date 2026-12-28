import type { ComponentProps } from 'react';
import styles from './Button.module.css';

interface ButtonProps extends Omit<ComponentProps<'button'>, 'className'> {
  /** `danger` is for actions that someone can't undo themselves, such as deleting their account. */
  variant?: 'primary' | 'secondary' | 'danger';
  /**
   * While the button's own action runs. Looks and acts like `disabled`, but keeps the focus, so a
   * dialog that the action opens can give the focus back.
   */
  isBusy?: boolean;
}

export function Button({
  variant = 'primary',
  type = 'button',
  isBusy = false,
  onClick,
  ...buttonProps
}: ButtonProps) {
  const className = [styles.button, styles[variant]].join(' ');
  return (
    <button
      type={type}
      className={className}
      aria-disabled={isBusy || undefined}
      onClick={isBusy ? undefined : onClick}
      {...buttonProps}
    />
  );
}
