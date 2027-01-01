import type { ComponentProps } from 'react';
import styles from './Select.module.css';

interface SelectProps extends Omit<ComponentProps<'select'>, 'className' | 'children'> {
  /** The text of each value. */
  options: Record<string, string>;
}

/** A list to choose one value from. Give it a label. */
export function Select({ options, ...selectProps }: SelectProps) {
  return (
    <select {...selectProps} className={styles.select}>
      {Object.entries(options).map(([value, text]) => (
        <option key={value} value={value}>
          {text}
        </option>
      ))}
    </select>
  );
}
