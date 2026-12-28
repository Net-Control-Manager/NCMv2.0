import type { ExternalServiceKeyStatusResponse } from '../../../api';
import { StatusMessage } from '../../../components/StatusMessage';

const DATE_FORMAT = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' });

interface KeyStatusProps extends Pick<ExternalServiceKeyStatusResponse, 'updatedAt'> {
  isJustSaved: boolean;
}

export function KeyStatus({ updatedAt, isJustSaved }: KeyStatusProps) {
  return (
    <StatusMessage>
      {isJustSaved && 'Saved. '}
      {updatedAt ? (
        <>
          This key is set. Last changed{' '}
          <time dateTime={updatedAt}>{DATE_FORMAT.format(new Date(updatedAt))}</time>.
        </>
      ) : (
        'This key is not set.'
      )}
    </StatusMessage>
  );
}
