import { useParams } from 'react-router';
import { z } from 'zod';
import { findGroupSection } from '../groupSections';

/** The Group and the section that the address of this page names, or undefined if it can't exist. */
export function useGroupAddress() {
  const { groupId, section: sectionName } = useParams();
  const section = findGroupSection(sectionName);

  // Checked here, because NCM answers such an ID as a faulty request and not as "not found".
  if (!section || !groupId || !z.guid().safeParse(groupId).success) return undefined;
  return { groupId, section };
}
