import { AdminPage } from '../../../components/AdminPage';
import { UnsavedWorkGuard } from '../../../components/UnsavedWorkGuard';
import { AdminGroupAccess } from './AdminGroupAccess';
import { DefaultEntrySections } from './DefaultEntrySections';

const isThisPage = (path: string) => path === '/admin/groups/types';

/** The Group Types, Net Types and Bands that every manager can choose (spec A3.7 AC5). */
export function DefaultEntriesPage() {
  return (
    <AdminPage title="Group Types, Net Types and Bands">
      <p>
        Every manager can choose from these lists, in this order. Managers can also type their own,
        which only they can choose and which aren&apos;t here.
      </p>
      <AdminGroupAccess>
        <UnsavedWorkGuard isSamePage={isThisPage}>
          <DefaultEntrySections />
        </UnsavedWorkGuard>
      </AdminGroupAccess>
    </AdminPage>
  );
}
