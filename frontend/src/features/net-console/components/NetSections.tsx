import { useNetSection } from '../hooks/useNetSection';
import { useScrollToSection } from '../hooks/useScrollToSection';
import { ComingLaterSection } from './ComingLaterSection';

/** All sections stay in the page, so changing between them loads nothing (spec A2B.1 AC8). */
export function NetSections() {
  const current = useNetSection();
  const ref = useScrollToSection(current);

  return (
    <div ref={ref}>
      <ComingLaterSection
        title="Active Stations"
        content="The Stations of this net"
        isHidden={current !== 'stations'}
      />
      <ComingLaterSection
        title="Net Timeline"
        content="What happened in this net"
        isHidden={current !== 'timeline'}
      />
      <ComingLaterSection
        title="Net Map"
        content="The Stations on a map"
        isHidden={current !== 'map'}
      />
      <ComingLaterSection
        title="Weather Conditions"
        content="The weather where the net is"
        isHidden={current !== 'weather'}
      />
      <ComingLaterSection
        title="Net Information"
        content="The details of this net"
        isHidden={current !== 'net-info'}
      />
    </div>
  );
}
