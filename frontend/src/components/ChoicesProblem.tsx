import { Button } from './Button';
import { ProblemMessage } from './ProblemMessage';

interface ChoicesProblemProps {
  /** The query for what can be chosen. */
  choices: { data: unknown; error: unknown; refetch: () => unknown };
  /** What they are, such as "Bands". */
  name: string;
}

/** Shown only if the choices for a field couldn't be loaded, so there is nothing to choose from. */
export function ChoicesProblem({ choices: { data, error, refetch }, name }: ChoicesProblemProps) {
  if (data || !error) return null;
  return (
    <div>
      <ProblemMessage error={error} />
      <Button variant="secondary" onClick={() => void refetch()}>
        Load the {name} again
      </Button>
    </div>
  );
}
