import type { FieldValues, UseFormReturn } from 'react-hook-form';
import { showProblem } from './showProblem';

/** The `onSubmit` of a form that shows the API's message if saving fails. */
export function submitForm<Values extends FieldValues>(
  form: UseFormReturn<Values>,
  save: (values: Values) => Promise<unknown>,
) {
  return form.handleSubmit(async (values) => {
    await save(values).catch((error: unknown) => {
      showProblem(form, error);
    });
  });
}
