import type { GroupResponse } from '../../../api';
import { SectionLinks } from '../../../components/SectionLinks';
import { UnsavedWorkGuard } from '../../../components/UnsavedWorkGuard';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import {
  GROUP_SECTIONS,
  type GroupSectionId,
  groupSectionPath,
  isPathOfGroup,
} from '../groupSections';
import { GroupSections } from './GroupSections';

interface GroupContentProps {
  group: GroupResponse;
  section: GroupSectionId;
}

/** The sections of a Group, and the links to them. */
export function GroupContent({ group, section }: GroupContentProps) {
  const { groupsPath } = useGroupAccess();

  return (
    <>
      <SectionLinks
        label="Sections of the Group"
        sections={GROUP_SECTIONS}
        currentSection={section}
        addressOf={(id) => groupSectionPath(group.id, id, groupsPath)}
      />
      <UnsavedWorkGuard isSamePage={(path) => isPathOfGroup(group.id, path, groupsPath)}>
        <GroupSections group={group} current={section} />
      </UnsavedWorkGuard>
    </>
  );
}
