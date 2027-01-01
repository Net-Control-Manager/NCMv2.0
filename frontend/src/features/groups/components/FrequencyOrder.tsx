import { useState } from 'react';
import type { GroupFrequencyResponse, GroupResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { StatusMessage } from '../../../components/StatusMessage';
import { useUnsavedWork } from '../../../hooks/useUnsavedWork';
import { frequencyName } from '../frequencyTexts';
import { useFrequencyOrder } from '../hooks/useFrequencyOrder';
import { FrequencyItem } from './FrequencyItem';
import { RowList } from './RowList';
import styles from './GroupFrequencies.module.css';

interface FrequencyOrderProps {
  group: GroupResponse;
  onSaved: () => void;
  onCancel: () => void;
}

/**
 * Changes the order with a button for each direction, which also works by keyboard. The pressed
 * button keeps the focus, because React gives it back after the row has moved.
 */
export function FrequencyOrder({ group, onSaved, onCancel }: FrequencyOrderProps) {
  const { rows, isChanged, move, save, isPending, error } = useFrequencyOrder(group, onSaved);
  const [movedId, setMovedId] = useState<string>();
  const movedPlace = rows.findIndex(({ id }) => id === movedId) + 1;
  useUnsavedWork(isChanged);

  function moveRow({ id }: GroupFrequencyResponse, step: 1 | -1) {
    setMovedId(id);
    move(id, step);
  }

  return (
    <div className={styles.list}>
      <RowList label="Group frequencies">
        {rows.map((frequency, index) => (
          <FrequencyItem key={frequency.id} frequency={frequency}>
            <Button
              variant="secondary"
              isUnavailable={index === 0 || isPending}
              aria-label={`Move up: ${frequencyName(frequency)}`}
              onClick={() => {
                moveRow(frequency, -1);
              }}
            >
              <span aria-hidden="true">↑</span> Up
            </Button>
            <Button
              variant="secondary"
              autoFocus={index === 0}
              isUnavailable={index === rows.length - 1 || isPending}
              aria-label={`Move down: ${frequencyName(frequency)}`}
              onClick={() => {
                moveRow(frequency, 1);
              }}
            >
              <span aria-hidden="true">↓</span> Down
            </Button>
          </FrequencyItem>
        ))}
      </RowList>
      <StatusMessage>
        {movedPlace > 0 &&
          isChanged &&
          `Now at place ${movedPlace.toString()} of ${rows.length.toString()}. The new order isn't saved yet.`}
      </StatusMessage>
      {!!error && <ProblemMessage error={error} />}
      <ButtonRow>
        <Button variant="secondary" disabled={isPending} onClick={onCancel}>
          Cancel
        </Button>
        <Button isBusy={isPending} onClick={save}>
          Save order
        </Button>
      </ButtonRow>
    </div>
  );
}
