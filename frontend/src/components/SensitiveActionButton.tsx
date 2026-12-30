import { type ComponentProps, useState } from 'react';
import { Button } from './Button';
import { SensitiveActionDialog } from './SensitiveActionDialog';

interface SensitiveActionButtonProps extends Omit<
  ComponentProps<typeof SensitiveActionDialog>,
  'isOpen' | 'onClose' | 'confirmLabel'
> {
  /** On the button, and on the one that confirms. */
  label: string;
  /** For a button in a table: what it is for, because screen readers don't see the row. */
  accessibleLabel?: string;
}

/** A button that asks first, and then does something. */
export function SensitiveActionButton({
  label,
  accessibleLabel,
  ...dialogProps
}: SensitiveActionButtonProps) {
  const [isOpen, setIsOpen] = useState(false);

  return (
    <>
      <Button
        variant="secondary"
        aria-label={accessibleLabel}
        onClick={() => {
          setIsOpen(true);
        }}
      >
        {label}
      </Button>
      <SensitiveActionDialog
        {...dialogProps}
        confirmLabel={label}
        isOpen={isOpen}
        onClose={() => {
          setIsOpen(false);
        }}
      />
    </>
  );
}
