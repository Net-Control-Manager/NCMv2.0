import type { ReactNode } from 'react';
import { type FieldValues, FormProvider, type UseFormReturn } from 'react-hook-form';
import { showProblem } from '../lib/showProblem';
import { Button } from './Button';
import { ErrorMessage } from './ErrorMessage';
import styles from './Form.module.css';

interface FormProps<Values extends FieldValues> {
  form: UseFormReturn<Values>;
  /** If this fails, the form shows the API's message, at the field it belongs to. */
  onSubmit: (values: Values) => Promise<unknown>;
  submitLabel: string;
  children: ReactNode;
}

export function Form<Values extends FieldValues>({
  form,
  onSubmit,
  submitLabel,
  children,
}: FormProps<Values>) {
  const { errors, isSubmitting } = form.formState;
  const submit = form.handleSubmit(async (values) => {
    await onSubmit(values).catch((error: unknown) => {
      showProblem(form, error);
    });
  });

  return (
    <FormProvider {...form}>
      <form className={styles.form} noValidate onSubmit={(event) => void submit(event)}>
        {children}
        {errors.root && <ErrorMessage>{errors.root.message}</ErrorMessage>}
        <Button type="submit" disabled={isSubmitting}>
          {submitLabel} <span aria-hidden="true">»</span>
        </Button>
      </form>
    </FormProvider>
  );
}
