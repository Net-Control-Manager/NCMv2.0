import type { AdminActionSearchRequest } from '../../../api';
import { AdminPage } from '../../../components/AdminPage';
import { ListTable } from '../../../components/ListTable';
import { TableSearch } from '../../../components/TableSearch';
import { useTableState } from '../../../hooks/useTableState';
import { ACTION_COLUMNS } from '../actionColumns';
import { useAdminActions } from '../hooks/useAdminActions';

const ALL_ACTIONS: AdminActionSearchRequest = { text: '' };

export function AdminActionsPage() {
  const tableState = useTableState({ id: 'happenedAt', desc: true }, ALL_ACTIONS);
  const { filters, changeFilters, pageQuery } = tableState;

  return (
    <AdminPage title="Admin Actions">
      <ListTable
        label="Admin actions"
        columns={ACTION_COLUMNS}
        list={useAdminActions(filters, pageQuery)}
        tableState={tableState}
        controls={
          <TableSearch
            label="Admin or action"
            onSearch={(text) => {
              changeFilters({ text });
            }}
          />
        }
      />
    </AdminPage>
  );
}
