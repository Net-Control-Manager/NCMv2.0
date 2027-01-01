import { DateTime } from '../../../components/DateTime';
import { LongText } from '../../../components/LongText';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { ERROR_KINDS } from '../../../lib/errorKinds';
import { useSystemError } from '../hooks/useSystemError';

/** Loaded on its own, because the list moves on while the error is open. */
export function SystemErrorDetails({ id }: { id: number }) {
  const { data: systemError, error } = useSystemError(id);

  if (error) return <ProblemMessage error={error} />;
  if (!systemError) return <p>Loading…</p>;
  return (
    <>
      <p>
        {ERROR_KINDS[systemError.kind]}: {systemError.subject}
        <br />
        First time: <DateTime value={systemError.firstAt} />
        <br />
        Last time: <DateTime value={systemError.lastAt} />
        <br />
        Times: {systemError.occurrences}
      </p>
      <LongText>{systemError.detail}</LongText>
    </>
  );
}
