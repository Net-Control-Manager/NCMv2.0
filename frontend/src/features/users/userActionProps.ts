import type { UserResponse } from '../../api';

/** For each thing an Admin can do with a User. */
export interface UserActionProps {
  user: UserResponse;
  /** Gets what to tell the Admin afterwards. */
  onDone: (message: string) => void;
}
