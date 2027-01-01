import type { FieldValues, UseFormReturn } from 'react-hook-form';
import { useAdminAction } from '../../../hooks/useAdminAction';
import { EMAIL_TEMPLATES_QUERY_KEY } from '../emailTemplateQueries';

/** Saving needs a recent 2FA code. Afterwards the next change is based on the saved version. */
export function useEmailEditor<Values extends FieldValues>(
  form: UseFormReturn<Values>,
  saveDraft: (values: Values) => Promise<Values>,
) {
  const { mutateAsync, data, recentLoginDialog } = useAdminAction(
    saveDraft,
    EMAIL_TEMPLATES_QUERY_KEY,
  );
  const isChanged = form.formState.isDirty;

  async function save(values: Values) {
    const savedValues = await mutateAsync(values);
    if (savedValues) form.reset(savedValues);
  }

  return { save, isSaved: !!data && !isChanged, isChanged, recentLoginDialog };
}
