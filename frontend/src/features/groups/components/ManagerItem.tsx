import { useId } from 'react';
import { Button } from '../../../components/Button';
import type { ShownManager } from '../../../lib/groupEndpoints';
import { managerName } from '../managerName';
import { RowListItem } from './RowListItem';

interface ManagerItemProps {
  manager: ShownManager;
  isOnlyOne: boolean;
  isBusy: boolean;
  /** Undefined if nobody can be removed now. */
  onRemove: (() => void) | undefined;
}

/** NCM decides whether someone can go, because it also knows who can still log in. */
export function ManagerItem({ manager, isOnlyOne, isBusy, onRemove }: ManagerItemProps) {
  const { isYou, isSuspended, callsign, email, firstName, lastName } = manager;
  const reasonId = useId();
  const fullName = [firstName, lastName].filter(Boolean).join(' ');

  return (
    <RowListItem
      actions={
        onRemove && (
          <Button
            variant="secondary"
            disabled={isOnlyOne}
            isBusy={isBusy}
            aria-label={isYou ? undefined : `Remove ${managerName(manager)}`}
            aria-describedby={isOnlyOne ? reasonId : undefined}
            onClick={onRemove}
          >
            {isYou ? 'Leave this Group' : 'Remove'}
          </Button>
        )
      }
    >
      <strong>{managerName(manager)}</strong>
      {fullName && ` · ${fullName}`}
      {callsign && email && ` · ${email}`}
      {isYou && ' (you)'}
      {isSuspended && ' · Suspended'}
      {isOnlyOne && onRemove && (
        <>
          <br />
          <small id={reasonId}>
            {isYou
              ? 'To leave, add another manager first.'
              : 'To remove this manager, add another one first.'}
          </small>
        </>
      )}
    </RowListItem>
  );
}
