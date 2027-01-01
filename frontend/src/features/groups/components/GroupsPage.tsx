import { useState } from 'react';
import { Button } from '../../../components/Button';
import { CreateGroupDialog } from '../../../components/CreateGroupDialog';
import { Page } from '../../../components/Page';
import { StatusMessage } from '../../../components/StatusMessage';
import { UnsavedWorkGuard } from '../../../components/UnsavedWorkGuard';
import type { CreatedGroup } from '../../../hooks/useCreateGroup';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { ArrivalMessage } from './ArrivalMessage';
import { GroupInvitations } from './GroupInvitations';
import { GroupList } from './GroupList';

/** The Groups that the User manages, and the invitations to others (spec A3.2 AC2, AC11). */
export function GroupsPage() {
  const { isOpen, open, close } = useDialogAddress('create-group');
  const [created, setCreated] = useState<CreatedGroup>();
  const [hasAnswered, setHasAnswered] = useState(false);

  return (
    <Page
      title="My Groups"
      isWide
      actions={
        <Button
          onClick={() => {
            setCreated(undefined);
            open();
          }}
        >
          Create New Group <span aria-hidden="true">+</span>
        </Button>
      }
    >
      <div>
        {/* Once the dialog is closed, because screen readers ignore the page behind it. */}
        <StatusMessage>{!isOpen && created && `${created.name} is created.`}</StatusMessage>
        {/* Not beside newer news: someone may manage the same Group again. */}
        {!created && !hasAnswered && <ArrivalMessage />}
        <GroupInvitations
          onAnswer={() => {
            setHasAnswered(true);
          }}
        />
      </div>
      <GroupList />
      <UnsavedWorkGuard isSamePage={(path) => path === '/groups'}>
        <CreateGroupDialog isOpen={isOpen} hasAddress onCreated={setCreated} onClose={close} />
      </UnsavedWorkGuard>
    </Page>
  );
}
