import { useId } from 'react';
import type { GroupManagerResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { managerName } from '../managerName';
import { RowListItem } from './RowListItem';

interface ManagerItemProps {
  manager: GroupManagerResponse;
  isOnlyOne: boolean;
  isBusy: boolean;
  onRemove: () => void;
}

/** NCM decides whether someone can go, because it also knows who can still log in. */
export function ManagerItem({ manager, isOnlyOne, isBusy, onRemove }: ManagerItemProps) {
  const { isYou, firstName, lastName } = manager;
  const reasonId = useId();
  const fullName = [firstName, lastName].filter(Boolean).join(' ');

  return (
    <RowListItem
      actions={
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
      }
    >
      <strong>{managerName(manager)}</strong>
      {fullName && ` · ${fullName}`}
      {isYou && ' (you)'}
      {isOnlyOne && (
        <>
          <br />
          <small id={reasonId}>To leave, add another manager first.</small>
        </>
      )}
    </RowListItem>
  );
}
