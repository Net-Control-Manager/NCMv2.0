import { Button } from '../../../components/Button';
import { ButtonRow } from '../../../components/ButtonRow';
import { Dialog } from '../../../components/Dialog';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { NET_PERMISSION_LEVELS } from '../netPermissionLevels';
import {
  SAMPLE_ADDITIONAL_OPERATORS,
  SAMPLE_OTHER_ROLES,
  SAMPLE_PRIVILEGED_ROLES,
} from '../sampleNet';
import { NetPermissionList } from './NetPermissionList';

const { full, editNet, editStations } = NET_PERMISSION_LEVELS;

export function NetOperatorsDialog() {
  const { isOpen, close } = useDialogAddress('operators');

  return (
    <Dialog
      isOpen={isOpen}
      onClose={close}
      title="Net Operators"
      description="This net is made up, so permissions can't be changed."
    >
      <NetPermissionList
        title="Privileged Role Operators"
        permissions={SAMPLE_PRIVILEGED_ROLES}
        levels={{ full }}
      />
      <NetPermissionList
        title="Other Net Roles"
        permissions={SAMPLE_OTHER_ROLES}
        levels={NET_PERMISSION_LEVELS}
      />
      <NetPermissionList
        title="Additional Net Operators"
        permissions={SAMPLE_ADDITIONAL_OPERATORS}
        levels={{ remove: 'Remove Operator', full, editNet, editStations }}
      />
      <ButtonRow>
        <Button variant="secondary" disabled>
          <span aria-hidden="true">+</span> Add Operator
        </Button>
        <Button variant="secondary" onClick={close}>
          Close
        </Button>
      </ButtonRow>
    </Dialog>
  );
}
