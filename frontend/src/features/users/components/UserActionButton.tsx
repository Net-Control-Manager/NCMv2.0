import { type ComponentProps, useState } from 'react';
import { Button } from '../../../components/Button';
import { SensitiveActionDialog } from '../../../components/SensitiveActionDialog';

interface UserActionButtonProps extends Omit<
  ComponentProps<typeof SensitiveActionDialog>,
  'isOpen' | 'onClose' | 'confirmLabel'
> {
  /** On the button, and on the one that confirms. */
  label: string;
}

/** A button that asks first, and then does something with a User. */
export function UserActionButton({ label, ...dialogProps }: UserActionButtonProps) {
  const [isOpen, setIsOpen] = useState(false);

  return (
    <>
      <Button
        variant="secondary"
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
