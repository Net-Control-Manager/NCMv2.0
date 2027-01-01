import * as RadixPopover from '@radix-ui/react-popover';
import { useState } from 'react';
import { ButtonLink } from '../components/ButtonLink';
import { Icon } from '../components/Icon';
import { useSystemErrors } from '../hooks/useSystemErrors';
import { LatestErrors } from './LatestErrors';
import styles from './Notifications.module.css';

const OPEN_ERRORS = { text: '', isSolved: false };
const LATEST_TEN = { size: 10, sort: ['lastAt,desc'] };

/**
 * The open errors, on every page of the portal (spec A2.7 AC23). They are loaded when a page opens
 * or gets the focus, and never by a timer: that would keep the session alive on every page. Give it
 * the page's address as `key`, so that each page loads them again.
 */
export function Notifications() {
  const [isOpen, setIsOpen] = useState(false);
  const { data, isError } = useSystemErrors(OPEN_ERRORS, LATEST_TEN);
  const count = data?.page.totalElements;

  return (
    <RadixPopover.Root open={isOpen} onOpenChange={setIsOpen}>
      <RadixPopover.Trigger
        className={styles.trigger}
        aria-label={
          count === undefined ? 'Notifications' : `Notifications, open errors: ${String(count)}`
        }
      >
        <Icon name="bell" />
        {!!count && <span className={styles.count}>{count > 99 ? '99+' : count}</span>}
      </RadixPopover.Trigger>
      <RadixPopover.Portal>
        <RadixPopover.Content className={styles.popup} align="end" aria-label="Notifications">
          <h2 className={styles.title}>Open errors: {count ?? '…'}</h2>
          {isError && <p>The errors could not be loaded.</p>}
          <LatestErrors errors={data?.content ?? []} />
          <ButtonLink
            to="/admin/logs/error"
            onClick={() => {
              setIsOpen(false);
            }}
          >
            All errors
          </ButtonLink>
        </RadixPopover.Content>
      </RadixPopover.Portal>
    </RadixPopover.Root>
  );
}
