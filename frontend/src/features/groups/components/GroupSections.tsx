import type { GroupResponse } from '../../../api';
import { ComingLaterSection } from '../../../components/ComingLaterSection';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useScrollToSection } from '../../../hooks/useScrollToSection';
import type { GroupSectionId } from '../groupSections';
import { AdminInformationSection } from './AdminInformationSection';
import { GroupInformationSection } from './GroupInformationSection';
import { GroupManagersSection } from './GroupManagersSection';
import { GroupTextsSection } from './GroupTextsSection';
import { NetTemplatesSection } from './NetTemplatesSection';
import { ShownGroupTextsSection } from './ShownGroupTextsSection';
import { ShownNetTemplatesSection } from './ShownNetTemplatesSection';

const SECTIONS_OF_MANAGERS = {
  Information: GroupInformationSection,
  NetTemplates: NetTemplatesSection,
  GroupTexts: GroupTextsSection,
};
const SECTIONS_OF_ADMINS = {
  Information: AdminInformationSection,
  NetTemplates: ShownNetTemplatesSection,
  GroupTexts: ShownGroupTextsSection,
};

interface GroupSectionsProps {
  group: GroupResponse;
  current: GroupSectionId;
}

/** All sections stay in the page, so changing between them loads and loses nothing (spec A3.3 AC1). */
export function GroupSections({ group, current }: GroupSectionsProps) {
  const { isAdmin } = useGroupAccess();
  const { Information, NetTemplates, GroupTexts } = isAdmin
    ? SECTIONS_OF_ADMINS
    : SECTIONS_OF_MANAGERS;
  const ref = useScrollToSection(current);

  return (
    <div ref={ref}>
      <Information group={group} isHidden={current !== 'information'} />
      <GroupManagersSection group={group} isHidden={current !== 'managers'} />
      <NetTemplates group={group} isHidden={current !== 'templates'} />
      <GroupTexts group={group} isHidden={current !== 'preambles'} />
      <ComingLaterSection
        title="POIs"
        content="Places that matter to the nets of the Group"
        isHidden={current !== 'pois'}
      />
    </div>
  );
}
