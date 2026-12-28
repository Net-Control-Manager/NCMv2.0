import type { AdminSetupResponse } from '../../../api';
import { AuthenticatorAppKey } from '../../../components/AuthenticatorAppKey';
import { TextField } from '../../../components/TextField';
import { TotpCodeField } from '../../../components/TotpCodeField';

interface AdminSetupFieldsProps {
  setup: AdminSetupResponse;
  autoFocus?: boolean;
}

/** What every new Admin enters. For a form with `adminSetupRules`. */
export function AdminSetupFields({ setup, autoFocus }: AdminSetupFieldsProps) {
  return (
    <>
      <TextField
        name="firstName"
        label="First name"
        autoComplete="given-name"
        autoFocus={autoFocus}
      />
      <TextField name="lastName" label="Last name" autoComplete="family-name" />
      <AuthenticatorAppKey secret={setup.secret} setupUri={setup.setupUri} />
      <TotpCodeField />
    </>
  );
}
