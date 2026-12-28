import * as RadixDialog from '@radix-ui/react-dialog';
import { type ReactNode, useRef } from 'react';
import styles from './Dialog.module.css';

interface DialogProps {
  title: string;
  description: string;
  isOpen: boolean;
  onClose: () => void;
  children: ReactNode;
}

/**
 * Closes with its button or Escape, but not with a click beside it: a stray tap would lose what
 * someone typed. The backdrop is our own element because Radix's adds a `<style>` to the page,
 * which our Content-Security-Policy blocks.
 */
export function Dialog({ title, description, isOpen, onClose, children }: DialogProps) {
  const openerRef = useRef<Element>(null);

  return (
    <RadixDialog.Root
      open={isOpen}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
    >
      <RadixDialog.Portal>
        <div className={styles.backdrop}>
          <RadixDialog.Content
            className={styles.dialog}
            onOpenAutoFocus={() => {
              openerRef.current = document.activeElement;
            }}
            onCloseAutoFocus={(event) => {
              // Radix returns the focus only to its own trigger button, which we do not use.
              event.preventDefault();
              if (openerRef.current instanceof HTMLElement) openerRef.current.focus();
            }}
            onInteractOutside={(event) => {
              event.preventDefault();
            }}
          >
            <RadixDialog.Title className={styles.title}>{title}</RadixDialog.Title>
            <RadixDialog.Description className={styles.description}>
              {description}
            </RadixDialog.Description>
            {children}
            {/* Last, so the focus starts in the content. */}
            <RadixDialog.Close className={styles.close} aria-label="Close">
              ×
            </RadixDialog.Close>
          </RadixDialog.Content>
        </div>
      </RadixDialog.Portal>
    </RadixDialog.Root>
  );
}
