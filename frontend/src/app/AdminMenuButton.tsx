import { useState } from 'react';
import { Button } from '../components/Button';
import { Dialog } from '../components/Dialog';
import { AdminLinks } from './AdminLinks';
import { AdminMenu } from './AdminMenu';
import styles from './AdminMenuButton.module.css';

/** Opens the admin menu where the screen has no room for it (spec A2.7 AC1). */
export function AdminMenuButton() {
  const [isOpen, setIsOpen] = useState(false);

  function close() {
    setIsOpen(false);
  }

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
        onClose={close}
      >
        <div className={styles.content}>
          <AdminLinks onChoose={close} />
          <AdminMenu onChoose={close} />
        </div>
      </Dialog>
    </>
  );
}
