import { z } from 'zod';
import { requiredTextRule } from '../../lib/groupRules';

/** The limits of the backend (spec A3.4 AC7). */
export const MAX_CALLSIGNS = 200;
const CALLSIGN = /^(?=.*[A-Z0-9])[A-Z0-9-]{3,20}$/;

export const rollCallSchema = z.object({
  name: requiredTextRule(100, 'Enter the name of the Roll Call.'),
  /** In capitals and in the order in which they are called. */
  callsigns: z.array(z.string()),
  /** The field for the next one. Whoever saves with a text in it most likely forgot to add it. */
  newCallsign: z
    .string()
    .refine((typed) => !typed.trim(), 'Press “Add” to put this into the list, or empty the field.'),
});

export type RollCallValues = z.infer<typeof rollCallSchema>;

/** Why a callsign, in capitals, can't be added to these, or undefined if it can. */
export function whyNotAdded(callsign: string, callsigns: string[]) {
  if (!callsign) return 'Enter a callsign.';
  if (!CALLSIGN.test(callsign)) return 'Use 3 to 20 letters, digits and hyphens.';
  const place = callsigns.indexOf(callsign) + 1;
  if (place > 0) return `${callsign} is already in the list, at place ${place.toString()}.`;
  if (callsigns.length >= MAX_CALLSIGNS) {
    return `A Roll Call can have at most ${MAX_CALLSIGNS.toString()} callsigns.`;
  }
}
