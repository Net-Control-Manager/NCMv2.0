import { AdminPage } from '../../../components/AdminPage';
import { NotFoundPage } from '../../../components/NotFoundPage';
import { Page } from '../../../components/Page';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { readProblem } from '../../../lib/problem';
import type { GroupSectionId } from '../groupSections';
import { useGroup } from '../hooks/useGroup';
import { AdminGroupState } from './AdminGroupState';
import { GroupContent } from './GroupContent';
import { NotLoadedPage } from './NotLoadedPage';

interface LoadedGroupPageProps {
  groupId: string;
  section: GroupSectionId;
}

/** In the frame of the public site or of the portal. */
export function LoadedGroupPage({ groupId, section }: LoadedGroupPageProps) {
  const { isAdmin } = useGroupAccess();
  const { data: group, error, refetch } = useGroup(groupId);

  // Also while the page is open: someone else may have deleted the Group or removed this User.
  if (readProblem(error)?.code === 'NOT_FOUND') return <NotFoundPage />;
  if (!group) return <NotLoadedPage error={error} onTryAgain={() => void refetch()} />;
  if (isAdmin) {
    return (
      <AdminPage title={group.name}>
        <AdminGroupState group={group} />
        <GroupContent group={group} section={section} />
      </AdminPage>
    );
  }
  return (
    <Page title={group.name} isWide>
      <GroupContent group={group} section={section} />
    </Page>
  );
}
