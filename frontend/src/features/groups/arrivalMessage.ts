/**
 * In the history entry of a page, and not in its address, which nginx logs. `ArrivalMessage` takes
 * it out of there when the page opens.
 */
export interface ArrivalState {
  /** What was done on the page before, such as why a Group isn't in the list any more. */
  arrivalMessage?: string;
}
