import * as RadixDialog from '@radix-ui/react-dialog';
import { type ComponentProps, type ReactNode, useState } from 'react';
import { Icon } from './Icon';
import styles from './DialogWindow.module.css';

export interface DialogWindowProps {
  title: string;
  description: string;
  /** For a dialog with choices side by side. */
  isWide?: boolean;
  /** For a step with serious effects: a dark red frame, and this icon above the title. */
  warningIcon?: ComponentProps<typeof Icon>['name'];
  children: ReactNode;
}

/**
 * The part of a `Dialog` that exists only while it is open. A click beside it does nothing: a
 * stray tap would lose what someone typed. The backdrop is our own element because Radix's adds a
 * `<style>` to the page, which our Content-Security-Policy blocks.
 */
export function DialogWindow({
  title,
  description,
  isWide,
  warningIcon,
  children,
}: DialogWindowProps) {
  // Asked before anything is on the screen: a field with autoFocus takes the focus right after.
  const [opener] = useState(() => document.activeElement);

  return (
    <div className={styles.backdrop}>
      <RadixDialog.Content
        className={[styles.dialog, isWide && styles.wide, warningIcon && styles.warning]
          .filter(Boolean)
          .join(' ')}
        onCloseAutoFocus={(event) => {
          // Radix returns the focus only to its own trigger button, which we do not use.
          event.preventDefault();
          if (opener instanceof HTMLElement) opener.focus();
        }}
        onInteractOutside={(event) => {
          event.preventDefault();
        }}
      >
        {warningIcon && (
          <div className={styles.warningIcon}>
            <Icon name={warningIcon} size="large" />
          </div>
        )}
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
  );
}
