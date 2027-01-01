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
  const { callsigns, isSaving, message, add, remove, move, removeButtonRef } = useCallsignList();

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
        <Button
          variant="secondary"
          isUnavailable={isSaving}
          onClick={() => {
            add();
            setFocus('newCallsign');
          }}
        >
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
            removeButtonRef={removeButtonRef(callsign)}
            onRemove={() => {
              remove(callsign);
            }}
          />
        ))}
      </CallsignOrder>
    </div>
  );
}
