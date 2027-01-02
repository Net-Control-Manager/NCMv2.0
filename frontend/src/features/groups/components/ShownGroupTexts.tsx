import { RichText } from '../../../components/RichText';
import type { GroupTextKind } from '../groupTextKinds';
import { useGroupTexts } from '../hooks/useGroupTexts';
import { ShownEntries } from './ShownEntries';

interface ShownGroupTextsProps {
  kind: GroupTextKind;
  groupId: string;
}

/** The Preambles or Closings of a Group, where they can't be changed. */
export function ShownGroupTexts({ kind, groupId }: ShownGroupTextsProps) {
  return (
    <ShownEntries
      kindName={kind.name}
      list={useGroupTexts(kind, groupId)}
      columnsFor={kind.columnsFor}
      contentFor={({ name, text }) => <RichText html={text} label={`Text of “${name}”`} />}
    />
  );
}
