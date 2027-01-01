import { ButtonLink } from './ButtonLink';
import { ButtonRow } from './ButtonRow';
import { Page } from './Page';

/** For an address that NCM doesn't have, and for what the visitor may not know about. */
export function NotFoundPage() {
  return (
    <Page title="This page doesn't exist">
      <p>
        The address may have a mistake in it. Or what was here is gone, or your account has no
        access to it.
      </p>
      <ButtonRow>
        <ButtonLink to="/">Go to the home page</ButtonLink>
      </ButtonRow>
    </Page>
  );
}
