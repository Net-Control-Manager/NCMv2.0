import type { ReactNode, Ref } from 'react';
import styles from './ActionOutcome.module.css';
import { ProblemMessage } from './ProblemMessage';
import { StatusMessage } from './StatusMessage';

interface ActionOutcomeProps {
  /** Give it the focus if the button of the action is gone. */
  ref: Ref<HTMLDivElement>;
  error: unknown;
  /** What was done. */
  children: ReactNode;
}

/** Says what became of an action on something in a list. Render it also while it is empty. */
export function ActionOutcome({ ref, error, children }: ActionOutcomeProps) {
  return (
    <div ref={ref} tabIndex={-1} className={styles.outcome}>
      <StatusMessage>{children}</StatusMessage>
      {!!error && <ProblemMessage error={error} />}
    </div>
  );
}
