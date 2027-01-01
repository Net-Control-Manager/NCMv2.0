import { useRef, useState } from 'react';
import type { GroupResponse } from '../../../api';
import { ActionOutcome } from '../../../components/ActionOutcome';
import { frequencyName } from '../frequencyTexts';
import { useRemoveFrequency } from '../hooks/useRemoveFrequency';
import { FrequencyList } from './FrequencyList';
import { FrequencyOrder } from './FrequencyOrder';
import styles from './GroupFrequencies.module.css';

/** The frequencies that a Group often uses. Everything is done in the row (spec A3.3 AC3). */
export function GroupFrequencies({ group }: { group: GroupResponse }) {
  const [view, setView] = useState<'LIST' | 'ORDER' | 'LIST_AFTER_ORDER'>('LIST');
  const [message, setMessage] = useState('');
  const outcomeRef = useRef<HTMLDivElement>(null);
  const removal = useRemoveFrequency(group.id);

  function forgetOutcome() {
    setMessage('');
    removal.reset();
  }

  return (
    <div className={styles.list}>
      <p className={styles.hint}>
        The frequencies that the Group often uses, in your own words, such as 146.520 MHz. Each one
        is saved on its own.
      </p>
      <ActionOutcome ref={outcomeRef} error={removal.error}>
        {message}
      </ActionOutcome>
      {view === 'ORDER' ? (
        <FrequencyOrder
          group={group}
          onSaved={() => {
            setView('LIST_AFTER_ORDER');
            setMessage('The new order is saved.');
          }}
          onCancel={() => {
            setView('LIST_AFTER_ORDER');
          }}
        />
      ) : (
        <FrequencyList
          group={group}
          isRemoving={removal.isPending}
          isFocusOnOrder={view === 'LIST_AFTER_ORDER'}
          onStart={forgetOutcome}
          onOrder={() => {
            forgetOutcome();
            setView('ORDER');
          }}
          onSaved={() => {
            setMessage('The frequency is saved.');
          }}
          onRemove={(frequency) => {
            forgetOutcome();
            removal.mutate(frequency, {
              onSuccess: () => {
                setMessage(`${frequencyName(frequency)} is removed.`);
              },
              // The button that had the focus is gone with its row.
              onSettled: () => outcomeRef.current?.focus(),
            });
          }}
        />
      )}
    </div>
  );
}
