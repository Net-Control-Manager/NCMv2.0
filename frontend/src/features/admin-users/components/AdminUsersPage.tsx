import type { AdminSearchRequest } from '../../../api';
import { AdminPage } from '../../../components/AdminPage';
import { Button } from '../../../components/Button';
import { ListTable } from '../../../components/ListTable';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { TableSearch } from '../../../components/TableSearch';
import { useTableState } from '../../../hooks/useTableState';
import { ADMIN_COLUMNS } from '../adminColumns';
import { useAdminEditor } from '../hooks/useAdminEditor';
import { useAdmins } from '../hooks/useAdmins';
import { SetupFilter } from './SetupFilter';

const ALL_ADMINS: AdminSearchRequest = { text: '' };

export function AdminUsersPage() {
  const tableState = useTableState({ id: 'email', desc: false }, ALL_ADMINS);
  const { filters, changeFilters, pageQuery } = tableState;
  const { editAdmin, rowEditor, recentLoginDialog } = useAdminEditor();

  return (
    <AdminPage title="Admin Users">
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
          </>
        }
        rowActions={(admin) => (
          <Button
            variant="secondary"
            aria-label={`Edit ${admin.email}`}
            onClick={() => {
              editAdmin(admin);
            }}
          >
            Edit
          </Button>
        )}
      />
      <RecentLoginDialog {...recentLoginDialog} />
    </AdminPage>
  );
}
