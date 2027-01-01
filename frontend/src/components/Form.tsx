import type { ReactNode } from 'react';
import { type FieldValues, FormProvider, type UseFormReturn } from 'react-hook-form';
import { submitForm } from '../lib/submitForm';
import { Button } from './Button';
import { ErrorMessage } from './ErrorMessage';
import styles from './Form.module.css';

interface FormProps<Values extends FieldValues> {
  form: UseFormReturn<Values>;
  /** If this fails, the form shows the API's message, at the field it belongs to. */
  onSubmit: (values: Values) => Promise<unknown>;
  submitLabel: ReactNode;
  /** Puts the button beside a single field. */
  isInline?: boolean;
  /** Uses the whole width, for long texts. */
  isWide?: boolean;
  children: ReactNode;
}

export function Form<Values extends FieldValues>({
  form,
  onSubmit,
  submitLabel,
  isInline,
  isWide,
  children,
}: FormProps<Values>) {
  const { errors, isSubmitting } = form.formState;
  const submit = submitForm(form, onSubmit);

  return (
    <FormProvider {...form}>
      <form
        className={[isInline ? styles.inline : styles.form, isWide && styles.wide]
          .filter(Boolean)
          .join(' ')}
        noValidate
        onSubmit={(event) => {
          // In a dialog, React would otherwise also send the form of the page around it.
          event.stopPropagation();
          void submit(event);
        }}
      >
        {children}
        {errors.root && (
          <div className={styles.error}>
            <ErrorMessage>{errors.root.message}</ErrorMessage>
          </div>
        )}
        <Button type="submit" disabled={isSubmitting}>
          {submitLabel} <span aria-hidden="true">»</span>
        </Button>
      </form>
    </FormProvider>
  );
}
