import type { ReactNode } from 'react';
import { ButtonRow } from './ButtonRow';

import { Panel } from './Panel';
import { PanelError } from './PanelError';

interface LinkRefusedPanelProps {
  title?: string;
  reason?: string;
  /** Links that help the visitor on, such as to the page that sends a new link. */
  children: ReactNode;
}

/** Instead of the form, because a one-use link that was refused never works again. */
export function LinkRefusedPanel({
  title = "This link doesn't work",
  reason = 'It was already used, is too old, or is not complete.',
  children,
}: LinkRefusedPanelProps) {
  return (
    <Panel title={title}>
      <PanelError>{reason}</PanelError>
      <ButtonRow>{children}</ButtonRow>
    </Panel>
  );
}
