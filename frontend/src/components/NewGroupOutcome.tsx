import { useEffect, useRef } from 'react';
import type { NewGroupResult } from '../hooks/useNewGroup';
import { Button } from './Button';
import { ButtonRow } from './ButtonRow';
import { ManagerOutcomeItem } from './ManagerOutcomeItem';
import { MissingLogo } from './MissingLogo';
import styles from './NewGroupOutcome.module.css';

interface NewGroupOutcomeProps {
  result: NewGroupResult;
  onDone: () => void;
}

/**
 * What became of the logo and the managers of a new Group. What failed can be tried again, and the
 * Group itself can't be created a second time here.
 */
export function NewGroupOutcome({ result, onDone }: NewGroupOutcomeProps) {
  const { group, logoError, managers } = result;
  const outcomeRef = useRef<HTMLDivElement>(null);

  // The form is gone, and with it the button that had the focus.
  useEffect(() => {
    outcomeRef.current?.focus();
  }, []);

  return (
    <div ref={outcomeRef} tabIndex={-1} className={styles.outcome}>
      {logoError && <MissingLogo groupId={group.id} problem={logoError} />}
      {managers.length > 0 && (
        <section>
          <h3 className={styles.title}>Managers</h3>
          <ul className={styles.managers}>
            {managers.map((manager) => (
              <ManagerOutcomeItem key={manager.contact} groupId={group.id} outcome={manager} />
            ))}
          </ul>
        </section>
      )}
      <ButtonRow>
        <Button onClick={onDone}>Done</Button>
      </ButtonRow>
    </div>
  );
}
