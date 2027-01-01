import type { ReactNode } from 'react';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { GroupAccessContext } from '../../../hooks/useGroupAccess';
import { useRecentLogin } from '../../../hooks/useRecentLogin';
import { ADMIN_ENDPOINTS } from '../../../lib/groupEndpoints';
import { ADMIN_GROUPS_QUERY_KEY } from '../../../lib/portalQueries';

/** Shown like an answer of NCM, where the change was started. Everything typed is still there. */
const NO_CODE: unknown = {
  code: 'RECENT_CODE_REQUIRED',
  detail: 'Nothing is changed, because NCM needs a new code first. Try again.',
};

/**
 * Around every page about Groups in the admin portal. What is below uses the endpoints for Admins.
 * If a change needs a recent code (spec A3.7 AC6), this asks for it and then goes on.
 */
export function AdminGroupAccess({ children }: { children: ReactNode }) {
  const { runWithRecentLogin, recentLoginDialog } = useRecentLogin();

  async function run<Result>(change: () => Promise<Result>) {
    const done = await runWithRecentLogin(async () => ({ result: await change() }));
    if (!done) throw NO_CODE;
    return done.result;
  }

  return (
    <GroupAccessContext
      value={{
        isAdmin: true,
        groupsPath: '/admin/groups',
        queryKey: ADMIN_GROUPS_QUERY_KEY,
        endpoints: ADMIN_ENDPOINTS,
        run,
      }}
    >
      {children}
      <RecentLoginDialog {...recentLoginDialog} />
    </GroupAccessContext>
  );
}
