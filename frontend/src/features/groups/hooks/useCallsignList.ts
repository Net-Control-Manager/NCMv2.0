import { useState } from 'react';
import { useController, useFormContext } from 'react-hook-form';
import { type RollCallValues, whyNotAdded } from '../rollCallRules';

/** Adds, removes and moves the callsigns in the form of a Roll Call. */
export function useCallsignList() {
  const { control, formState, getValues, setError, setFocus, setValue, clearErrors } =
    useFormContext<RollCallValues>();
  const {
    field: { value: callsigns, onChange },
  } = useController({ control, name: 'callsigns' });
  /** What screen readers hear about the last one that was added or removed. */
  const [message, setMessage] = useState('');

  /** Puts the typed one at the end. */
  function add() {
    if (formState.isSubmitting) return;
    const callsign = getValues('newCallsign').trim().toUpperCase();
    const problem = whyNotAdded(callsign, callsigns);
    if (problem) {
      setError('newCallsign', { message: problem });
    } else {
      onChange([...callsigns, callsign]);
      setValue('newCallsign', '');
      clearErrors('newCallsign');
      setMessage(`${callsign} is added at place ${(callsigns.length + 1).toString()}.`);
    }
    setFocus('newCallsign');
  }

  function remove(callsign: string) {
    onChange(callsigns.filter((other) => other !== callsign));
    setMessage(`${callsign} is removed.`);
  }

  /** To the place that the other one has now. */
  function move(callsign: string, other: string) {
    const place = callsigns.indexOf(other);
    onChange(callsigns.filter((kept) => kept !== callsign).toSpliced(place, 0, callsign));
    setMessage('');
  }

  return { callsigns, isSaving: formState.isSubmitting, message, add, remove, move };
}
