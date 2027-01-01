import { ComingLaterSection } from '../../../components/ComingLaterSection';
import { useScrollToSection } from '../../../hooks/useScrollToSection';
import type { GroupSectionId } from '../groupSections';

/** All sections stay in the page, so changing between them loads and loses nothing (spec A3.3 AC1). */
export function GroupSections({ current }: { current: GroupSectionId }) {
  const ref = useScrollToSection(current);

  return (
    <div ref={ref}>
      <ComingLaterSection
        title="Group Information"
        content="The name, logo and frequencies of the Group"
        isHidden={current !== 'information'}
      />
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
