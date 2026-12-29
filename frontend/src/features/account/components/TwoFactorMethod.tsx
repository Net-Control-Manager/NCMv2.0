import type { ReactNode } from 'react';
import { PanelItem } from './PanelItem';

interface TwoFactorMethodProps {
  name: string;
  isOn: boolean;
  explanation: string;
  /** Why turning it on couldn't start. */
  error: unknown;
  /** The buttons that change it. */
  children: ReactNode;
}

export function TwoFactorMethod({ name, isOn, ...itemProps }: TwoFactorMethodProps) {
  return <PanelItem title={`${name}: ${isOn ? 'on' : 'off'}`} {...itemProps} />;
}
