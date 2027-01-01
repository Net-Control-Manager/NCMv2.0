import { useId } from 'react';
import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { useFocusAfterEditing } from '../../../hooks/useFocusAfterEditing';
import { MAX_FREQUENCIES } from '../../../lib/groupRules';
import styles from './GroupFrequencies.module.css';

interface FrequencyListActionsProps {
  count: number;
  /** One at a time, so that nothing typed is lost. */
  isEditing: boolean;
  isAdding: boolean;
  isFocusOnOrder: boolean;
  onAdd: () => void;
  onOrder: () => void;
}

export function FrequencyListActions({
  count,
  isEditing,
  isAdding,
  isFocusOnOrder,
  onAdd,
  onOrder,
}: FrequencyListActionsProps) {
  const actionsRef = useFocusAfterEditing<HTMLDivElement>(isAdding);
  const reasonId = useId();
  const reason = isEditing
    ? 'Save or cancel the open frequency first.'
    : count >= MAX_FREQUENCIES &&
      `A Group can have at most ${MAX_FREQUENCIES.toString()} frequencies.`;

  return (
    <div ref={actionsRef} className={styles.list}>
      <ButtonRow>
        <Button
          variant="secondary"
          disabled={!!reason}
          aria-describedby={reason ? reasonId : undefined}
          onClick={onAdd}
        >
          Add Frequency <span aria-hidden="true">+</span>
        </Button>
        {count > 1 && (
          <Button
            variant="secondary"
            disabled={isEditing}
            autoFocus={isFocusOnOrder}
            aria-describedby={isEditing ? reasonId : undefined}
            onClick={onOrder}
          >
            Change the order
          </Button>
        )}
      </ButtonRow>
      {reason && (
        <p id={reasonId} className={styles.reason}>
          {reason}
        </p>
      )}
    </div>
  );
}
