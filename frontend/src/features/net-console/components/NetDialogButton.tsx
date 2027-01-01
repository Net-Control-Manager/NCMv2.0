import type { ComponentProps } from 'react';
import type { DialogName } from '../../../hooks/dialogNames';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { NetAction } from './NetAction';

interface NetDialogButtonProps {
  /** The name of the dialog in the address. */
  name: DialogName;
  icon: ComponentProps<typeof NetAction>['icon'];
  label: string;
}

export function NetDialogButton({ name, icon, label }: NetDialogButtonProps) {
  const { open } = useDialogAddress(name);

  return <NetAction icon={icon} label={label} onClick={open} />;
}
