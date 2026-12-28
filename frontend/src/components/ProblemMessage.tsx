import { problemText } from '../lib/problem';
import { PanelError } from './PanelError';

/** Why a request outside a form failed, in the API's own words if it answered. */
export function ProblemMessage({ error }: { error: unknown }) {
  return <PanelError>{problemText(error)}</PanelError>;
}
