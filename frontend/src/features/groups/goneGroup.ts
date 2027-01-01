/**
 * In the history entry of My Groups, and not in its address, which nginx logs. My Groups takes it
 * out of there when it opens.
 */
export interface GoneGroupState {
  /** Why a Group isn't in the list any more. */
  goneGroup?: string;
}
