import { useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { changeRollCall, createRollCall, type RollCallResponse } from '../../../api';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { explainConflict, isConflict, readProblem } from '../../../lib/problem';
import { rollCallSchema, type RollCallValues } from '../rollCallRules';
import { rollCallsQuery, useRollCalls } from './useRollCalls';

interface RollCallEditorOptions {
  groupId: string;
  /** The one to change. Without it, a new one is created. */
  rollCall?: RollCallResponse;
  onSaved: (rollCall: RollCallResponse) => void;
}

/** The form for one Roll Call. If someone else changed it first, everything typed stays. */
export function useRollCallEditor({ groupId, rollCall, onSaved }: RollCallEditorOptions) {
  const queryClient = useQueryClient();
  // Keeps the list loaded, so that after a conflict it has what is saved now.
  useRollCalls(groupId);
  /** The one that the typed values are based on. */
  const [base, setBase] = useState(rollCall);
  const form = useSchemaForm(rollCallSchema, {
    name: rollCall?.name ?? '',
    callsigns: rollCall?.callsigns ?? [],
    newCallsign: '',
  });
  const { mutateAsync } = useGroupChange(async ({ name, callsigns }: RollCallValues) => {
    const body = { name, callsigns };
    const { data } = base
      ? await changeRollCall({
          path: { groupId, rollCallId: base.id },
          query: { version: base.version },
          body,
        })
      : await createRollCall({ path: { groupId }, body });
    return data;
  });

  async function save(values: RollCallValues) {
    try {
      onSaved(await mutateAsync(values));
    } catch (error) {
      throw explainRefusal(error);
    }
  }

  /** Saving again then replaces what the visitor was told about. */
  function explainRefusal(error: unknown) {
    const latest = queryClient.getQueryData(rollCallsQuery(groupId).queryKey);
    if (!base || !latest || !readProblem(error)) return error;
    const saved = latest.find(({ id }) => id === base.id);
    if (!saved) {
      setBase(undefined);
      return {
        ...readProblem(error),
        detail:
          'Another manager deleted this Roll Call. Save again to create it anew with what you have here.',
      };
    }
    if (isConflict(error)) setBase(saved);
    return explainConflict(
      error,
      `Another manager changed this Roll Call first. Saved now: “${saved.name}” with ${saved.callsigns.join(', ') || 'no callsigns'}. Save again to replace it with yours.`,
    );
  }

  return { form, save, isNew: !base };
}
