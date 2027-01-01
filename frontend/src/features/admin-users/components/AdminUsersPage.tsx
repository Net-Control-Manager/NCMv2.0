import { useState } from 'react';
import type { AdminSearchRequest } from '../../../api';
import { AdminPage } from '../../../components/AdminPage';
import { ListTable } from '../../../components/ListTable';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { StatusMessage } from '../../../components/StatusMessage';
import { TableSearch } from '../../../components/TableSearch';
import { useOwnAdmin } from '../../../hooks/useOwnAdmin';
import { useTableState } from '../../../hooks/useTableState';
import { ADMIN_COLUMNS } from '../adminColumns';
import { useAdminEditor } from '../hooks/useAdminEditor';
import { useAdmins } from '../hooks/useAdmins';
import { AdminActions } from './AdminActions';
import { InviteAdmin } from './InviteAdmin';
import { SetupFilter } from './SetupFilter';

const ALL_ADMINS: AdminSearchRequest = { text: '' };

export function AdminUsersPage() {
  const tableState = useTableState({ id: 'email', desc: false }, ALL_ADMINS);
  const { filters, changeFilters, pageQuery } = tableState;
  const { editAdmin, rowEditor, recentLoginDialog } = useAdminEditor();
  const { data: ownAdmin } = useOwnAdmin();
  const [message, setMessage] = useState('');

  return (
    <AdminPage title="Admin Users">
      <StatusMessage>{message}</StatusMessage>
      <ListTable
        label="Admins"
        columns={ADMIN_COLUMNS}
        list={useAdmins(filters, pageQuery)}
        tableState={tableState}
        rowEditor={rowEditor}
        controls={
          <>
            <TableSearch
              label="Email address or name"
              onSearch={(text) => {
                changeFilters({ text });
              }}
            />
            <SetupFilter isSetupComplete={filters.isSetupComplete} onChange={changeFilters} />
            <InviteAdmin onDone={setMessage} />
          </>
        }
        rowActions={(admin) => (
          <AdminActions
            admin={admin}
            isOwn={admin.id === ownAdmin?.id}
            onEdit={() => {
              editAdmin(admin);
            }}
            onDone={setMessage}
          />
        )}
      />
      <RecentLoginDialog {...recentLoginDialog} />
    </AdminPage>
  );
}
