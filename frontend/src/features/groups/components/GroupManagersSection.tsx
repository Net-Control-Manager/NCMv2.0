import type { GroupResponse } from '../../../api';
import { SectionBox } from '../../../components/SectionBox';
import { AddManagerForm } from './AddManagerForm';
import { GroupPart } from './GroupPart';
import { ManagerList } from './ManagerList';
import { OpenInvitations } from './OpenInvitations';

interface GroupManagersSectionProps {
  group: GroupResponse;
  isHidden: boolean;
}

export function GroupManagersSection({ group, isHidden }: GroupManagersSectionProps) {
  return (
    <SectionBox title="Group Managers" isHidden={isHidden}>
      <p>All managers have the same rights. Each can change the Group, remove others and leave.</p>
      <ManagerList group={group} />
      <GroupPart title="Add a manager">
        <AddManagerForm groupId={group.id} />
      </GroupPart>
      <GroupPart title="Open invitations">
        <OpenInvitations groupId={group.id} />
      </GroupPart>
    </SectionBox>
  );
}
