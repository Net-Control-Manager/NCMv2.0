import type { GroupResponse } from '../../../api';
import { SectionBox } from '../../../components/SectionBox';
import { CLOSING, PREAMBLE } from '../groupTextKinds';
import { GroupPart } from './GroupPart';
import { ReadOnlyNotice } from './ReadOnlyNotice';
import { ShownGroupTexts } from './ShownGroupTexts';

interface ShownGroupTextsSectionProps {
  group: GroupResponse;
  isHidden: boolean;
}

/** `GroupTextsSection` for an Admin, who can't change any of it (spec A3.7 AC3). */
export function ShownGroupTextsSection({ group, isHidden }: ShownGroupTextsSectionProps) {
  return (
    <SectionBox title="Preambles & Closings" isHidden={isHidden}>
      {!group.isDeleted && <ReadOnlyNotice />}
      <GroupPart title="Preambles">
        <ShownGroupTexts kind={PREAMBLE} groupId={group.id} />
      </GroupPart>
      <GroupPart title="Closings">
        <ShownGroupTexts kind={CLOSING} groupId={group.id} />
      </GroupPart>
    </SectionBox>
  );
}
