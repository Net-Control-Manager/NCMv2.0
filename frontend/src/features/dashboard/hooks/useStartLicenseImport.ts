import { useMutation } from '@tanstack/react-query';
import { startLicenseImport } from '../../../api';

/** Needs no recent code (spec A2.3 AC12). The import goes on after the answer. */
export function useStartLicenseImport() {
  return useMutation({ mutationFn: () => startLicenseImport() });
}
