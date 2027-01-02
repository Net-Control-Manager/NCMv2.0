import { z } from 'zod';
import { addDefaultEntry, type DefaultEntryResponse, renameDefaultEntry } from '../../../api';
import { TextField } from '../../../components/TextField';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { requiredTextRule } from '../../../lib/groupRules';
import type { DefaultEntryKind } from '../defaultEntryKinds';
import { defaultEntriesQuery } from '../hooks/useDefaultEntries';
import { useEntrySave } from '../hooks/useEntrySave';
import { type EntryDialogProps, EntryFormDialog } from './EntryFormDialog';

const schema = z.object({ name: requiredTextRule(50, 'Enter a name.') });

interface DefaultEntryDialogProps extends EntryDialogProps<DefaultEntryResponse> {
  entryKind: DefaultEntryKind;
}

/** Creates a default entry or gives it a new name, while it is open. */
export function DefaultEntryDialog({ entryKind, entry, ...dialog }: DefaultEntryDialogProps) {
  const { kind, name: kindName, usedBy } = entryKind;
  const form = useSchemaForm(schema, { name: entry?.name ?? '' });
  const { save, isNew } = useEntrySave({
    kindName,
    entry,
    listKey: defaultEntriesQuery(entryKind).queryKey,
    send: async (body: z.infer<typeof schema>, base) => {
      const { data } = base
        ? await renameDefaultEntry({
            path: { entryId: base.id },
            query: { kind, version: base.version },
            body,
          })
        : await addDefaultEntry({ query: { kind }, body });
      return data;
    },
    describeSaved: ({ name }) => `Saved now: “${name}”.`,
  });

  return (
    <EntryFormDialog
      {...dialog}
      kindName={kindName}
      description={
        isNew
          ? 'It goes to the end of the list, and every manager can choose it.'
          : `The new name shows at once in all ${usedBy} that use it.`
      }
      isNew={isNew}
      form={form}
      save={save}
    >
      <TextField name="name" label="Name" autoComplete="off" />
    </EntryFormDialog>
  );
}
