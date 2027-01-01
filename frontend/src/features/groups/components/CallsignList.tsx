import { useRef } from 'react';
import { useFormContext } from 'react-hook-form';
import { Button } from '../../../components/Button';
import { StatusMessage } from '../../../components/StatusMessage';
import { TextField } from '../../../components/TextField';
import { useCallsignList } from '../hooks/useCallsignList';
import { MAX_CALLSIGNS, type RollCallValues } from '../rollCallRules';
import { CallsignOrder } from './CallsignOrder';
import { CallsignRow } from './CallsignRow';
import styles from './CallsignList.module.css';

/** The callsigns in the form of a Roll Call (spec A3.4 AC7). */
export function CallsignList() {
  const { setFocus } = useFormContext<RollCallValues>();
  const { callsigns, isSaving, message, add, remove, move } = useCallsignList();
  const removeButtons = useRef(new Map<string, HTMLButtonElement>());

  /** Keeps the focus near the removed one, so that several can be removed in a row. */
  function removeAt(index: number, callsign: string) {
    const neighbor = callsigns[index + 1] ?? callsigns[index - 1];
    if (neighbor) removeButtons.current.get(neighbor)?.focus();
    else setFocus('newCallsign');
    remove(callsign);
  }

  return (
    <div className={styles.part}>
      <div
        className={styles.newCallsign}
        onKeyDown={(event) => {
          if (event.key !== 'Enter') return;
          // Otherwise Enter would save the Roll Call.
          event.preventDefault();
          add();
        }}
      >
        <TextField
          name="newCallsign"
          label="Add a callsign"
          hint="New ones go to the end of the list."
          isInCapitals
          autoComplete="off"
          autoCorrect="off"
          spellCheck={false}
        />
        <Button variant="secondary" isUnavailable={isSaving} onClick={add}>
          Add
        </Button>
      </div>
      <p className={styles.count}>
        {callsigns.length === 0
          ? 'No callsigns yet'
          : `${callsigns.length.toString()} of at most ${MAX_CALLSIGNS.toString()} callsigns`}
      </p>
      <StatusMessage>{message}</StatusMessage>
      <CallsignOrder callsigns={callsigns} onMove={move}>
        {callsigns.map((callsign, index) => (
          <CallsignRow
            key={callsign}
            callsign={callsign}
            place={index + 1}
            isReadOnly={isSaving}
            removeButtonRef={(button) => {
              if (button) removeButtons.current.set(callsign, button);
              else removeButtons.current.delete(callsign);
            }}
            onRemove={() => {
              removeAt(index, callsign);
            }}
          />
        ))}
      </CallsignOrder>
    </div>
  );
}
