import { useParams } from 'react-router';
import { z } from 'zod';
import { NotFoundPage } from '../../../components/NotFoundPage';
import { findGroupSection } from '../groupSections';
import { LoadedGroupPage } from './LoadedGroupPage';

/** Everything about one Group that its managers can change (spec A3.3). */
export function GroupPage() {
  const { groupId, section: sectionName } = useParams();
  const section = findGroupSection(sectionName);

  // Checked here, because NCM answers such an ID as a faulty request and not as "not found".
  if (!section || !z.guid().safeParse(groupId).success) return <NotFoundPage />;
  return <LoadedGroupPage key={groupId} groupId={groupId ?? ''} section={section} />;
}
