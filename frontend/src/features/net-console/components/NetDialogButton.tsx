import type { ComponentProps } from 'react';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { NetAction } from './NetAction';

interface NetDialogButtonProps {
  /** The name of the dialog in the address. */
  name: Parameters<typeof useDialogAddress>[0];
  icon: ComponentProps<typeof NetAction>['icon'];
  label: string;
}

export function NetDialogButton({ name, icon, label }: NetDialogButtonProps) {
  const { open } = useDialogAddress(name);

  return <NetAction icon={icon} label={label} onClick={open} />;
}
