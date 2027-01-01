import { useBands } from '../hooks/useBands';
import { Button } from './Button';
import { ProblemMessage } from './ProblemMessage';

/** Shown only if the Bands couldn't be loaded, so there is nothing to choose from. */
export function BandsProblem() {
  const { data: bands, error, refetch } = useBands();

  if (bands || !error) return null;
  return (
    <div>
      <ProblemMessage error={error} />
      <Button variant="secondary" onClick={() => void refetch()}>
        Load the Bands again
      </Button>
    </div>
  );
}
