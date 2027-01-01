import { changeGroupLogo } from '../api';
import { useGroupChange } from './useGroupChange';

interface NewLogo {
  groupId: string;
  logo: File;
  /** Of the logo that the page shows. Nothing if the Group has none. */
  version?: string;
}

export function useChangeGroupLogo() {
  return useGroupChange(({ groupId, logo, version }: NewLogo) =>
    changeGroupLogo({
      path: { groupId },
      query: version ? { version } : undefined,
      body: logo,
    }),
  );
}
