/** Something with a name that a Group saves for its nets, such as a Roll Call. */
export interface SavedEntry {
  id: string;
  name: string;
  /** Goes up with each change, so that nobody overwrites what they haven't seen. */
  version: number;
}
