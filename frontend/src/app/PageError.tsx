import { Button } from '../components/Button';
import { ButtonRow } from '../components/ButtonRow';
import { ErrorMessage } from '../components/ErrorMessage';
import { Page } from '../components/Page';

/** Mostly seen after an update of NCM: a tab that was open then can't load further pages. */
export function PageError() {
  return (
    <Page title="NCM">
      <ErrorMessage>This page could not be loaded. NCM may have been updated.</ErrorMessage>
      <ButtonRow>
        <Button
          onClick={() => {
            window.location.reload();
          }}
        >
          Load again
        </Button>
      </ButtonRow>
    </Page>
  );
}
