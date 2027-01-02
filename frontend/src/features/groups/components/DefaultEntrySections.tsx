import { useLocation } from 'react-router';
import { SectionLinks } from '../../../components/SectionLinks';
import { useScrollToSection } from '../../../hooks/useScrollToSection';
import { DEFAULT_ENTRY_KINDS } from '../defaultEntryKinds';
import { DefaultEntriesSection } from './DefaultEntriesSection';

/** One section for each kind. Without a name in the address that exists, it is the first. */
export function DefaultEntrySections() {
  const { hash } = useLocation();
  const { id: current } =
    DEFAULT_ENTRY_KINDS.find(({ id }) => `#${id}` === hash) ?? DEFAULT_ENTRY_KINDS[0];
  const ref = useScrollToSection(current);

  return (
    <>
      <SectionLinks
        label="Lists"
        sections={DEFAULT_ENTRY_KINDS}
        currentSection={current}
        addressOf={(id) => ({ hash: id })}
      />
      <div ref={ref}>
        {DEFAULT_ENTRY_KINDS.map((entryKind) => (
          <DefaultEntriesSection
            key={entryKind.id}
            entryKind={entryKind}
            isHidden={entryKind.id !== current}
          />
        ))}
      </div>
    </>
  );
}
