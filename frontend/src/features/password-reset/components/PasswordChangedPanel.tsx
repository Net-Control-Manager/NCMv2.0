import type { PasswordResetResponse } from '../../../api';
import { ButtonLink } from '../../../components/ButtonLink';
import { ButtonRow } from '../../../components/ButtonRow';
import { Panel } from '../../../components/Panel';

export function PasswordChangedPanel({ account }: PasswordResetResponse) {
  return (
    <Panel title="Your password is changed" description="You can now log in with it.">
      <ButtonRow>
        <ButtonLink to={account === 'ADMIN' ? '/admin/login' : '/login'}>Log in</ButtonLink>
      </ButtonRow>
    </Panel>
  );
}
