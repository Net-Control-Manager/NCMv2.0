import type { ComponentProps } from 'react';
import type { DialogName } from '../../../hooks/dialogNames';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { BarAction } from '../../../components/BarAction';

interface NetDialogButtonProps {
  /** The name of the dialog in the address. */
  name: DialogName;
  icon: ComponentProps<typeof BarAction>['icon'];
  label: string;
}

export function NetDialogButton({ name, icon, label }: NetDialogButtonProps) {
  const { open } = useDialogAddress(name);

  return <BarAction icon={icon} label={label} onClick={open} />;
}
