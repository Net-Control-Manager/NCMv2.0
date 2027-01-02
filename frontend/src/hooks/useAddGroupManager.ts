import { useMutation, useQueryClient } from '@tanstack/react-query';
import { toInvitation } from '../lib/groupRules';
import { readProblem } from '../lib/problem';
import { groupQueryKey, useGroupAccess } from './useGroupAccess';

interface NewManager {
  groupId: string;
  /** A callsign or an email address. */
  contact: string;
}

/**
 * Adds a manager by callsign, or invites an email address, and answers what happened. For an
 * address the text is always the same: nobody learns whether it has an account (spec A3.2 AC10).
 */
export function useAddGroupManager() {
  const queryClient = useQueryClient();
  const access = useGroupAccess();
  return useMutation({
    mutationFn: async ({ groupId, contact }: NewManager) => {
      const body = toInvitation(contact);
      try {
        await access.run(() => access.endpoints.inviteManager({ path: { groupId }, body }));
      } catch (error) {
        // Also if an earlier try worked, but its answer never came.
        if (readProblem(error)?.code !== 'ALREADY_MANAGER') throw error;
        return `${contact.toUpperCase()} already manages the Group.`;
      }
      return body.email
        ? `An invitation is on its way to ${contact}.`
        : `${contact.toUpperCase()} now manages the Group and gets an email.`;
    },
    onSettled: (_answer, _error, { groupId }) => {
      void queryClient.invalidateQueries({ queryKey: groupQueryKey(access, groupId) });
    },
  });
}
