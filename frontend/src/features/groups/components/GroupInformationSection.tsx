import type { GroupResponse } from '../../../api';
import { SectionBox } from '../../../components/SectionBox';
import { DeleteGroupPart } from './DeleteGroupPart';
import { GroupFrequencies } from './GroupFrequencies';
import { GroupInformationForm } from './GroupInformationForm';
import { GroupLogoPart } from './GroupLogoPart';
import { GroupPart } from './GroupPart';

interface GroupInformationSectionProps {
  group: GroupResponse;
  isHidden: boolean;
}

/** Each part is saved on its own, so managers who change different things don't disturb each other. */
export function GroupInformationSection({ group, isHidden }: GroupInformationSectionProps) {
  return (
    <SectionBox title="Group Information" isHidden={isHidden}>
      <GroupInformationForm group={group} />
      <GroupPart title="Logo">
        <GroupLogoPart group={group} />
      </GroupPart>
      <GroupPart title="Group frequencies">
        <GroupFrequencies group={group} />
      </GroupPart>
      <GroupPart title="Delete this Group">
        <DeleteGroupPart group={group} />
      </GroupPart>
    </SectionBox>
  );
}
