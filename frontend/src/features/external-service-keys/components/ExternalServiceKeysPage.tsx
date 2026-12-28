import { ErrorMessage } from '../../../components/ErrorMessage';
import { Page } from '../../../components/Page';
import { useExternalServiceKeys } from '../hooks/useExternalServiceKeys';
import { ExternalServiceKeyPanel } from './ExternalServiceKeyPanel';

export function ExternalServiceKeysPage() {
  const { data: keys, isPending, isError } = useExternalServiceKeys();

  return (
    <Page title="External Service Keys">
      {isPending && <p role="status">Loading…</p>}
      {isError && <ErrorMessage>The keys could not be loaded.</ErrorMessage>}
      {keys?.map((key) => (
        <ExternalServiceKeyPanel key={key.name} {...key} />
      ))}
    </Page>
  );
}
