import type { ComponentProps } from 'react';
import type { To } from 'react-router';
import { BarAction } from './BarAction';
import { BarActions } from './BarActions';

interface SectionLink {
  id: string;
  label: string;
  icon: ComponentProps<typeof BarAction>['icon'];
}

interface SectionLinksProps<Section extends SectionLink> {
  /** What the page is about, such as "Sections of the net". */
  label: string;
  sections: readonly Section[];
  currentSection: Section['id'];
  addressOf: (section: Section['id']) => To;
}

/** The sections of a page, as real links, so each has an address and Back works. */
export function SectionLinks<Section extends SectionLink>({
  label,
  sections,
  currentSection,
  addressOf,
}: SectionLinksProps<Section>) {
  return (
    <nav aria-label={label}>
      <BarActions>
        {sections.map(({ id, label: name, icon }) => (
          <BarAction
            key={id}
            icon={icon}
            label={name}
            to={addressOf(id)}
            isCurrent={id === currentSection}
          />
        ))}
      </BarActions>
    </nav>
  );
}
