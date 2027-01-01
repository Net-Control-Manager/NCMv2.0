import type { ReactNode } from 'react';
import { SAMPLE_NOTICE_ID } from '../sampleNet';
import styles from './SampleControls.module.css';

interface SampleControlsProps {
  label: string;
  children: ReactNode;
}

/** Controls that do nothing until M.A4. They are all disabled, and the page's notice says why. */
export function SampleControls({ label, children }: SampleControlsProps) {
  return (
    <fieldset
      disabled
      aria-label={label}
      aria-describedby={SAMPLE_NOTICE_ID}
      className={styles.controls}
    >
      {children}
    </fieldset>
  );
}
