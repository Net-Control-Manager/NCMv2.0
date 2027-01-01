import { TextField } from '../../../components/TextField';
import type { TypedLocation } from '../typedLocation';

interface LocationFieldProps {
  name: Exclude<keyof TypedLocation, 'isCrossing'>;
  label: string;
  hint?: string;
}

/** A location of someone else, so the browser must not keep it. */
export function LocationField(props: LocationFieldProps) {
  return <TextField {...props} autoComplete="off" autoCorrect="off" spellCheck={false} />;
}
