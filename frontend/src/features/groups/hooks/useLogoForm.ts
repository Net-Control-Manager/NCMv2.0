import { useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import type { GroupResponse } from '../../../api';
import { useChangeGroupLogo } from '../../../hooks/useChangeGroupLogo';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { logoSchema } from '../../../lib/groupRules';
import { explainConflict, isConflict } from '../../../lib/problem';
import { groupQuery } from './useGroup';

/**
 * Uploads a new logo. It replaces only the one that the page showed when the file was chosen, or
 * that a refusal told this manager about (spec A3.3 AC6).
 */
export function useLogoForm({ id: groupId, logoVersion }: GroupResponse) {
  const queryClient = useQueryClient();
  const { queryKey } = groupQuery(useGroupAccess(), groupId);
  const form = useSchemaForm(logoSchema, { logo: undefined });
  const { isDirty: isChosen } = form.formState;
  const [seenVersion, setSeenVersion] = useState(logoVersion);
  if (!isChosen && seenVersion !== logoVersion) setSeenVersion(logoVersion);
  const { mutateAsync: changeLogo } = useChangeGroupLogo();
  const [uploads, setUploads] = useState(0);

  async function save({ logo }: { logo: File }) {
    try {
      await changeLogo({ groupId, logo, version: seenVersion });
    } catch (error) {
      const latest = queryClient.getQueryData(queryKey);
      if (latest && isConflict(error)) setSeenVersion(latest.logoVersion);
      throw explainConflict(
        error,
        'Someone else changed the logo first. Save again to replace the one that is shown now.',
      );
    }
    form.reset({ logo: undefined });
    setUploads(uploads + 1);
  }

  return { form, save, isChosen, uploads };
}
