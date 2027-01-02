import { useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import type { GroupFrequencyResponse, GroupResponse } from '../../../api';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import {
  EMPTY_FREQUENCY,
  type FrequencyFieldValues,
  frequencySchema,
  toFrequencyRequest,
} from '../../../lib/groupRules';
import { explainConflict, isConflict, readProblem } from '../../../lib/problem';
import { frequencyText } from '../frequencyTexts';
import { groupQuery } from './useGroup';

const NEW_ID = 'new';

interface EditedFrequency {
  id: string;
  /** The one that the typed values are based on. */
  version: number;
}

/**
 * Edits one frequency of a Group at a time, in its row, or a new one. What was typed is kept here,
 * so it stays if the row changes or goes because of another manager.
 */
export function useFrequencyEditor(
  { id: groupId, frequencies }: GroupResponse,
  onSaved: () => void,
) {
  const queryClient = useQueryClient();
  const access = useGroupAccess();
  const form = useSchemaForm(frequencySchema, EMPTY_FREQUENCY);
  const [edited, setEdited] = useState<EditedFrequency>();
  const isNew = edited?.id === NEW_ID;
  const isListed = frequencies.some(({ id }) => id === edited?.id);

  const { mutateAsync } = useGroupChange(async (values: FrequencyFieldValues) => {
    const body = toFrequencyRequest(values);
    return edited && isListed
      ? access.endpoints.changeFrequency({
          path: { groupId, frequencyId: edited.id },
          body: { ...body, version: edited.version },
        })
      : access.endpoints.addFrequency({ path: { groupId }, body });
  });

  function stop() {
    setEdited(undefined);
    form.reset(EMPTY_FREQUENCY);
  }

  async function save(values: FrequencyFieldValues) {
    try {
      await mutateAsync(values);
    } catch (error) {
      explainRefusal(error);
      return;
    }
    stop();
    onSaved();
  }

  /** Keeps the row open. Saving again then replaces what the visitor was told about. */
  function explainRefusal(error: unknown) {
    const latest = queryClient.getQueryData(groupQuery(access, groupId).queryKey)?.frequencies;
    const saved = latest?.find(({ id }) => id === edited?.id);
    if (saved && isConflict(error)) {
      setEdited({ id: saved.id, version: saved.version });
      throw explainConflict(
        error,
        `Someone else changed or moved this frequency first. Saved now: ${frequencyText(saved)}. Save again to replace it with yours.`,
      );
    }
    // The row itself says that someone removed it.
    if (!saved && isListed && readProblem(error)) return;
    throw error;
  }

  return {
    form,
    editedId: edited?.id,
    /** Whether the edited row stands below the others. */
    isAtEnd: !!edited && !isListed,
    isGone: !!edited && !isListed && !isNew,
    startAdding: () => {
      form.reset(EMPTY_FREQUENCY);
      setEdited({ id: NEW_ID, version: 0 });
    },
    startEditing: ({ id, version, bandId, frequency, backupFrequency }: GroupFrequencyResponse) => {
      form.reset({ bandId, frequency, backupFrequency: backupFrequency ?? '' });
      setEdited({ id, version });
    },
    stop,
    save,
  };
}

export type FrequencyEditorState = ReturnType<typeof useFrequencyEditor>;
