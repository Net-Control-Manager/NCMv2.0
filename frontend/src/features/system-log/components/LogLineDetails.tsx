import { DateTime } from '../../../components/DateTime';
import { LongText } from '../../../components/LongText';
import { ProblemMessage } from '../../../components/ProblemMessage';
import { useSystemLogLine } from '../hooks/useSystemLogLine';
import { LOG_LEVELS } from '../logLevels';

/** Loaded on its own, because the list moves on while the line is open. */
export function LogLineDetails({ id }: { id: number }) {
  const { data: line, error } = useSystemLogLine(id);

  if (error) return <ProblemMessage error={error} />;
  if (!line) return <p>Loading…</p>;
  return (
    <>
      <p>
        {LOG_LEVELS[line.level]}, <DateTime value={line.loggedAt} />
        <br />
        {line.source}
      </p>
      <LongText>{line.text}</LongText>
    </>
  );
}
