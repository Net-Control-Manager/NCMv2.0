import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { LoadingPage } from '../../../components/LoadingPage';
import { Page } from '../../../components/Page';
import { ProblemMessage } from '../../../components/ProblemMessage';

interface NotLoadedPageProps {
  /** Why it couldn't be loaded, or nothing while it is being loaded. */
  error: unknown;
  onTryAgain: () => void;
}

/** In place of a page of a Group whose data isn't here. */
export function NotLoadedPage({ error, onTryAgain }: NotLoadedPageProps) {
  if (!error) return <LoadingPage />;
  return (
    <Page title="NCM">
      <ProblemMessage error={error} />
      <ButtonRow>
        <Button onClick={onTryAgain}>Try again</Button>
      </ButtonRow>
    </Page>
  );
}
