import { changePassword } from '../../../api';
import { useSensitiveAction } from '../../../hooks/useSensitiveAction';

export function useChangePassword() {
  const { mutateAsync, reset, recentLoginDialog } = useSensitiveAction((newPassword: string) =>
    changePassword({ body: { newPassword } }),
  );

  return {
    // Without the reset, the password would stay in memory for as long as the page is open.
    changePassword: (newPassword: string) => mutateAsync(newPassword).finally(reset),
    recentLoginDialog,
  };
}
