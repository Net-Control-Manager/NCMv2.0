import { useLocation } from 'react-router';
import { NET_SECTIONS } from '../netSections';

/** The ID of the section in the address. Without one that exists, it is the first: Stations. */
export function useNetSection() {
  const { hash } = useLocation();
  const section = NET_SECTIONS.find(({ id }) => `#${id}` === hash) ?? NET_SECTIONS[0];
  return section.id;
}
