import { useLocation } from 'react-router';
import { SectionLinks } from '../../../components/SectionLinks';
import { useNetSection } from '../hooks/useNetSection';
import { NET_SECTIONS } from '../netSections';

/** An open dialog stays in the address. */
export function NetSectionLinks() {
  const { search } = useLocation();

  return (
    <SectionLinks
      label="Sections of the net"
      sections={NET_SECTIONS}
      currentSection={useNetSection()}
      addressOf={(id) => ({ search, hash: id })}
    />
  );
}
