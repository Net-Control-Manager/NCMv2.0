import type { GroupResponse } from '../../../api';
import { Form } from '../../../components/Form';
import { LogoField } from '../../../components/LogoField';
import { StatusMessage } from '../../../components/StatusMessage';
import { useUnsavedWork } from '../../../hooks/useUnsavedWork';
import { useLogoForm } from '../hooks/useLogoForm';

export function GroupLogoForm({ group }: { group: GroupResponse }) {
  const { form, save, uploads } = useLogoForm(group);
  const isChosen = form.formState.isDirty;
  useUnsavedWork(isChosen);

  return (
    <div>
      <Form form={form} onSubmit={save} submitLabel="Save logo" isWide>
        {/* A new one after each upload, because a page can't empty the browser's file field. */}
        <LogoField key={uploads} label="New logo" removeLabel="Don't use this file" />
      </Form>
      <StatusMessage>{uploads > 0 && !isChosen && 'The new logo is saved.'}</StatusMessage>
    </div>
  );
}
