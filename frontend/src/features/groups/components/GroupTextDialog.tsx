import type { GroupTextResponse } from '../../../api';
import { RichTextField } from '../../../components/RichTextField';
import { TextField } from '../../../components/TextField';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import type { GroupTextKind } from '../groupTextKinds';
import { groupTextSchema, type GroupTextValues } from '../groupTextRules';
import { useEntrySave } from '../hooks/useEntrySave';
import { groupTextsQuery, useGroupTexts } from '../hooks/useGroupTexts';
import { type EntryDialogProps, EntryFormDialog } from './EntryFormDialog';
import { SavedGroupText } from './SavedGroupText';

interface GroupTextDialogProps extends EntryDialogProps<GroupTextResponse> {
  kind: GroupTextKind;
  groupId: string;
}

/** Creates or changes a Preamble or a Closing, while it is open (spec A3.5 §3.2). */
export function GroupTextDialog({ kind, groupId, entry, ...dialog }: GroupTextDialogProps) {
  // Keeps the list loaded, so that after a conflict it has what is saved now.
  useGroupTexts(kind, groupId);
  const form = useSchemaForm(groupTextSchema, { name: entry?.name ?? '', text: entry?.text ?? '' });
  const { save, isNew, savedByOther } = useEntrySave({
    kindName: kind.name,
    entry,
    listKey: groupTextsQuery(useGroupAccess(), kind, groupId).queryKey,
    send: async (body: GroupTextValues, base) => {
      const { data } = base
        ? await kind.change({
            path: { groupId, textId: base.id },
            query: { version: base.version },
            body,
          })
        : await kind.create({ path: { groupId }, body });
      return data;
    },
    describeSaved: () => 'Above this message you see what is saved now.',
  });

  return (
    <EntryFormDialog
      {...dialog}
      kindName={kind.name}
      description={kind.purpose}
      isWide
      isNew={isNew}
      form={form}
      save={save}
    >
      <TextField name="name" label="Name" autoComplete="off" />
      <RichTextField name="text" label="Text" />
      {savedByOther && <SavedGroupText saved={savedByOther} />}
    </EntryFormDialog>
  );
}
