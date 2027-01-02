import { NotFoundPage } from '../../../components/NotFoundPage';
import { useGroupAddress } from '../hooks/useGroupAddress';
import { LoadedGroupPage } from './LoadedGroupPage';

/** Everything about one Group that its managers can change (spec A3.3). */
export function GroupPage() {
  const address = useGroupAddress();

  if (!address) return <NotFoundPage />;
  return <LoadedGroupPage key={address.groupId} {...address} />;
}
