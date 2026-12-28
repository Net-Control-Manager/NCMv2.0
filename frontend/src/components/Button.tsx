import type { ComponentProps } from 'react';
import styles from './Button.module.css';

interface ButtonProps extends Omit<ComponentProps<'button'>, 'className'> {
  /** `danger` is for actions that can't be undone, such as deleting an account. */
  variant?: 'primary' | 'secondary' | 'danger';
}

export function Button({ variant = 'primary', type = 'button', ...buttonProps }: ButtonProps) {
  const className = [styles.button, styles[variant]].join(' ');
  return <button type={type} className={className} {...buttonProps} />;
}
