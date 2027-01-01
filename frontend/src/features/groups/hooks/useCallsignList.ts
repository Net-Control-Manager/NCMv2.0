import { useFormContext } from 'react-hook-form';
import { useTextList } from '../../../hooks/useTextList';
import { type RollCallValues, whyNotAdded } from '../rollCallRules';

/** Adds, removes and moves the callsigns in the form of a Roll Call. */
export function useCallsignList() {
  const { getValues } = useFormContext<RollCallValues>();
  const { entries, add, change, ...list } = useTextList({
    name: 'callsigns',
    newName: 'newCallsign',
    toEntry: (typed) => typed.trim().toUpperCase(),
    whyNotAdded,
    describeAdded: (callsign, place) => `${callsign} is added at place ${place.toString()}.`,
  });

  /** To the place that the other one has now. */
  function move(callsign: string, other: string) {
    const place = entries.indexOf(other);
    change(entries.filter((kept) => kept !== callsign).toSpliced(place, 0, callsign));
  }

  return {
    ...list,
    callsigns: entries,
    /** Puts the typed one at the end. */
    add: () => {
      add(getValues('newCallsign'));
    },
    move,
  };
}
