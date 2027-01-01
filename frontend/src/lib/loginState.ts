import type { Path } from 'react-router';

/**
 * What the history entry of a login page remembers, outside the address: where the visitor wanted
 * to go, such as to My Groups from an email.
 */
export interface LoginState {
  returnTo?: Path;
}
