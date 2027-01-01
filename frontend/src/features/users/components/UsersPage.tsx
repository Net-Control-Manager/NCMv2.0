import { useState } from 'react';
import type { UserResponse, UserSearchRequest } from '../../../api';
import { AdminPage } from '../../../components/AdminPage';
import { Button } from '../../../components/Button';
import { ListTable } from '../../../components/ListTable';
import { StatusMessage } from '../../../components/StatusMessage';
import { TableSearch } from '../../../components/TableSearch';
import { useTableState } from '../../../hooks/useTableState';
import { useUsers } from '../hooks/useUsers';
import { USER_COLUMNS } from '../userColumns';
import { StatusFilter } from './StatusFilter';
import { UserDialog } from './UserDialog';

const ALL_USERS: UserSearchRequest = { text: '' };

export function UsersPage() {
  const tableState = useTableState({ id: 'email', desc: false }, ALL_USERS);
  const { filters, changeFilters, pageQuery } = tableState;
  // Not in the row: a User may leave the list with the change, for example when suspended.
  const [managedUser, setManagedUser] = useState<UserResponse>();
  const [message, setMessage] = useState('');

  return (
    <AdminPage title="Users">
      <StatusMessage>{message}</StatusMessage>
      <ListTable
        label="Users"
        columns={USER_COLUMNS}
        list={useUsers(filters, pageQuery)}
        tableState={tableState}
        controls={
          <>
            <TableSearch
              label="Email address or callsign"
              onSearch={(text) => {
                changeFilters({ text });
              }}
            />
            <StatusFilter status={filters.status} onChange={changeFilters} />
          </>
        }
        rowActions={(user) => (
          <Button
            variant="secondary"
            aria-label={`Manage ${user.email}`}
            onClick={() => {
              setMessage('');
              setManagedUser(user);
            }}
          >
            Manage
          </Button>
        )}
      />
      {managedUser && (
        <UserDialog
          user={managedUser}
          onDone={setMessage}
          onClose={() => {
            setManagedUser(undefined);
          }}
        />
      )}
    </AdminPage>
  );
}
