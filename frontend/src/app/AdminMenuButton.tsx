import { useState } from 'react';
import { Button } from '../components/Button';
import { Dialog } from '../components/Dialog';
import { AdminMenu } from './AdminMenu';

/** Opens the admin menu where the screen has no room for it (spec A2.7 AC1). */
export function AdminMenuButton() {
  const [isOpen, setIsOpen] = useState(false);

  return (
    <>
      <Button
        variant="secondary"
        aria-haspopup="dialog"
        onClick={() => {
          setIsOpen(true);
        }}
      >
        Menu
      </Button>
      <Dialog
        title="Menu"
        description="Choose a page of the admin portal."
        isOpen={isOpen}
        onClose={() => {
          setIsOpen(false);
        }}
      >
        <AdminMenu
          onChoose={() => {
            setIsOpen(false);
          }}
        />
      </Dialog>
    </>
  );
}
