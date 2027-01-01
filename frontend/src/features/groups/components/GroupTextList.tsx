import type { GroupTextResponse } from '../../../api';
import type { GroupTextKind } from '../groupTextKinds';
import { useGroupTexts } from '../hooks/useGroupTexts';
import { EntryList } from './EntryList';
import { GroupTextDialog } from './GroupTextDialog';

interface GroupTextListProps {
  kind: GroupTextKind;
  groupId: string;
  isCreating: boolean;
  onStopCreating: () => void;
}

/** The table of a Group's Preambles or Closings (spec A3.5 AC1, AC2). */
export function GroupTextList({ kind, groupId, ...creating }: GroupTextListProps) {
  return (
    <EntryList
      {...creating}
      kindName={kind.name}
      list={useGroupTexts(kind, groupId)}
      columnsFor={kind.columnsFor}
      remove={({ id: textId, version }: GroupTextResponse) =>
        kind.remove({ path: { groupId, textId }, query: { version } })
      }
      describeRemoval={({ name }) => `You can't bring “${name}” back.`}
      dialogFor={(dialog) => <GroupTextDialog {...dialog} kind={kind} groupId={groupId} />}
    />
  );
}
