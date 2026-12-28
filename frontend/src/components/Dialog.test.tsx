import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { useState } from 'react';
import { expect, test, vi } from 'vitest';
import { Dialog } from './Dialog';

function openDialog() {
  const onClose = vi.fn();
  render(
    <Dialog title="Turn on 2FA?" description="It protects your account." isOpen onClose={onClose}>
      <button>Turn on</button>
    </Dialog>,
  );
  return onClose;
}

test('AC22_theDialogTakesTheFocusAndSaysWhatItIsFor', () => {
  openDialog();

  const dialog = screen.getByRole('dialog', { name: 'Turn on 2FA?' });
  expect(dialog).toHaveAccessibleDescription('It protects your account.');
  expect(dialog).toContainElement(document.activeElement as HTMLElement);
});

test('AC22_escapeAndTheCloseButtonCloseTheDialog', () => {
  const onClose = openDialog();

  fireEvent.keyDown(document.body, { key: 'Escape' });
  expect(onClose).toHaveBeenCalledTimes(1);

  fireEvent.click(screen.getByRole('button', { name: 'Close' }));
  expect(onClose).toHaveBeenCalledTimes(2);
});

function DialogWithOpener() {
  const [isOpen, setIsOpen] = useState(false);
  return (
    <>
      <button
        onClick={() => {
          setIsOpen(true);
        }}
      >
        Open
      </button>
      <Dialog
        title="Turn on 2FA?"
        description="It protects your account."
        isOpen={isOpen}
        onClose={() => {
          setIsOpen(false);
        }}
      >
        <input aria-label="Code" />
      </Dialog>
    </>
  );
}

test('AC22_theFocusStartsInTheContentAndReturnsToTheButtonThatOpenedIt', async () => {
  render(<DialogWithOpener />);
  const opener = screen.getByRole('button', { name: 'Open' });
  opener.focus();
  fireEvent.click(opener);
  expect(screen.getByLabelText('Code')).toHaveFocus();

  fireEvent.keyDown(document.body, { key: 'Escape' });

  await waitFor(() => {
    expect(opener).toHaveFocus();
  });
});
