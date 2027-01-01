/** A prefix, a digit and letters, such as W1AW, VE3ABC or 2E0ABC. */
const AMATEUR_CALLSIGN = /^(?=.*[A-Z])[A-Z0-9]{1,3}\d[A-Z]{1,4}$/;
/** WRAA001, or one of the older kinds, such as KAA1234. */
const GMRS_CALLSIGN = /^([A-Z]{4}\d{3}|[A-Z]{3}\d{4})$/;

/** Only for a hint: a Group may have a callsign of any form (spec A3.2 §5.6). */
export function looksLikeACallsign(text: string) {
  const callsign = text.trim().toUpperCase();
  return AMATEUR_CALLSIGN.test(callsign) || GMRS_CALLSIGN.test(callsign);
}
