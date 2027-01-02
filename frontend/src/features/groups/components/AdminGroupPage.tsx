import { NotFoundPage } from '../../../components/NotFoundPage';
import { useGroupAddress } from '../hooks/useGroupAddress';
import { AdminGroupAccess } from './AdminGroupAccess';
import { LoadedGroupPage } from './LoadedGroupPage';

/** Everything about one Group, for an Admin, who can change a part of it (spec A3.7 AC2 to AC4). */
export function AdminGroupPage() {
  const address = useGroupAddress();

  if (!address) return <NotFoundPage />;
  return (
    <AdminGroupAccess key={address.groupId}>
      <LoadedGroupPage {...address} />
    </AdminGroupAccess>
  );
}
