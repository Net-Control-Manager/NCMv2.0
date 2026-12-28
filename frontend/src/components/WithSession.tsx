import type { ReactNode } from 'react';
import type { SessionResponse } from '../api';
import { useSession } from '../hooks/useSession';
import { Button } from './Button';
import { ButtonRow } from './ButtonRow';
import { ErrorMessage } from './ErrorMessage';
import { Page } from './Page';

/** Shows its content once it is known who the visitor is. */
export function WithSession({ children }: { children: (session: SessionResponse) => ReactNode }) {
  const { data: session, isError, refetch } = useSession();

  if (session) {
    return children(session);
  }
  if (isError) {
    return (
      <Page title="NCM">
        <ErrorMessage>NCM could not be reached.</ErrorMessage>
        <ButtonRow>
          <Button onClick={() => void refetch()}>Try again</Button>
        </ButtonRow>
      </Page>
    );
  }
  return (
    <Page title="NCM">
      <p role="status">Loading…</p>
    </Page>
  );
}
