import type { GroupResponse } from '../../../api';
import { ComingLaterSection } from '../../../components/ComingLaterSection';
import { useScrollToSection } from '../../../hooks/useScrollToSection';
import type { GroupSectionId } from '../groupSections';
import { GroupInformationSection } from './GroupInformationSection';

interface GroupSectionsProps {
  group: GroupResponse;
  current: GroupSectionId;
}

/** All sections stay in the page, so changing between them loads and loses nothing (spec A3.3 AC1). */
export function GroupSections({ group, current }: GroupSectionsProps) {
  const ref = useScrollToSection(current);

  return (
    <div ref={ref}>
      <GroupInformationSection group={group} isHidden={current !== 'information'} />
      <ComingLaterSection
        title="Group Managers"
        content="Who manages the Group"
        isHidden={current !== 'managers'}
      />
      <ComingLaterSection
        title="Net Templates"
        content="Starting settings for the nets of the Group"
        isHidden={current !== 'templates'}
      />
      <ComingLaterSection
        title="Preambles & Closings"
        content="Texts to read at the start and the end of a net"
        isHidden={current !== 'preambles'}
      />
      <ComingLaterSection
        title="POIs"
        content="Places that matter to the nets of the Group"
        isHidden={current !== 'pois'}
      />
    </div>
  );
}
