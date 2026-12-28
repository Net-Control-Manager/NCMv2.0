import type { FieldValues, Path, UseFormReturn } from 'react-hook-form';
import { readProblem } from './problem';

const NO_ANSWER = 'NCM could not be reached. Try again in a moment.';

/** Shows why a form was refused: at its fields if the API named them, otherwise below them. */
export function showProblem<Values extends FieldValues>(
  form: UseFormReturn<Values>,
  error: unknown,
) {
  const problem = readProblem(error);
  const fieldErrors = problem?.fieldErrors?.filter(({ field }) => field in form.getValues()) ?? [];

  fieldErrors.forEach(({ field, message }) => {
    form.setError(field as Path<Values>, { message });
  });
  if (fieldErrors.length === 0) {
    form.setError('root', { message: problem?.detail ?? NO_ANSWER });
  }
}
