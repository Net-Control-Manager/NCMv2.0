import { Page } from '../../../components/Page';
import { GroupInvitations } from './GroupInvitations';
import { GroupList } from './GroupList';

/** The Groups that the User manages, and the invitations to others (spec A3.2 AC2, AC11). */
export function GroupsPage() {
  return (
    <Page title="My Groups" isWide>
      <GroupInvitations />
      <GroupList />
    </Page>
  );
}
