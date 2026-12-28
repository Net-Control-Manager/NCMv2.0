import { useNavigate } from 'react-router';
import { deleteAccount } from '../../../api';
import { useForgetLogin } from '../../../hooks/useForgetLogin';
import { useSensitiveAction } from '../../../hooks/useSensitiveAction';

/** Tells the page that follows that an account was really deleted. */
export const ACCOUNT_DELETED = 'accountDeleted';

/** The API then ends every login of the account, also this one. */
export function useDeleteAccount() {
  const navigate = useNavigate();
  const forgetLogin = useForgetLogin();
  return useSensitiveAction(async () => {
    const answer = await deleteAccount();
    // First, because the account page sends someone who isn't logged in to the login page.
    await navigate('/account/deleted', { replace: true, state: ACCOUNT_DELETED });
    await forgetLogin();
    return answer;
  });
}
