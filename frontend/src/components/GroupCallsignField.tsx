import { useFormContext } from 'react-hook-form';
import { looksLikeACallsign } from '../lib/callsigns';
import styles from './GroupCallsignField.module.css';
import { TextField } from './TextField';

/**
 * The `callsign` field of a Group. It may have any form (spec A3.2 AC6), so it is shown as it is
 * typed and saved. Once someone leaves the field, a notice says if its form is unusual.
 */
export function GroupCallsignField() {
  const { watch, getFieldState, formState } = useFormContext<{ callsign: string }>();
  const callsign = watch('callsign');
  const { isTouched } = getFieldState('callsign', formState);
  const isUnusual = isTouched && callsign.trim() !== '' && !looksLikeACallsign(callsign);

  return (
    <div>
      <TextField
        name="callsign"
        label="Callsign"
        autoComplete="off"
        autoCorrect="off"
        spellCheck={false}
      />
      <p role="status" className={styles.notice}>
        {isUnusual &&
          "This doesn't look like a usual callsign, such as W1AW. You can still save it."}
      </p>
    </div>
  );
}
