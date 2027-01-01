import { PanelError } from './PanelError';

/** In place of a formatted text or its editor while the code isn't there. */
export function RichTextPartsMissing({ hasFailed }: { hasFailed: boolean }) {
  if (!hasFailed) return <p>Loading…</p>;
  return (
    <PanelError>
      This text could not be loaded. Check your connection, and then load the page again.
    </PanelError>
  );
}
