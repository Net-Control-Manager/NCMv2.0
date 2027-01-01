import { useState } from 'react';
import type { GroupResponse } from '../../../api';
import { useChangeGroupLogo } from '../../../hooks/useChangeGroupLogo';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { logoSchema } from '../../../lib/groupRules';
import { explainConflict } from '../../../lib/problem';

/** Uploads a new logo. It replaces only the one that the page shows (spec A3.3 AC6). */
export function useLogoForm({ id: groupId, logoVersion }: GroupResponse) {
  const form = useSchemaForm(logoSchema, { logo: undefined });
  const { mutateAsync: changeLogo } = useChangeGroupLogo();
  const [uploads, setUploads] = useState(0);

  async function save({ logo }: { logo: File }) {
    try {
      await changeLogo({ groupId, logo, version: logoVersion });
    } catch (error) {
      throw explainConflict(
        error,
        'Another manager changed the logo first. Save again to replace the one that is shown now.',
      );
    }
    form.reset({ logo: undefined });
    setUploads(uploads + 1);
  }

  return { form, save, uploads };
}
