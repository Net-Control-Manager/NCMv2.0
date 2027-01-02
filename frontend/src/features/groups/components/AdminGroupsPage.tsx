import type { GroupSearchRequest } from '../../../api';
import { AdminPage } from '../../../components/AdminPage';
import { ButtonLink } from '../../../components/ButtonLink';
import { ListTable } from '../../../components/ListTable';
import { TableSearch } from '../../../components/TableSearch';
import { useTableState } from '../../../hooks/useTableState';
import { useListedGroups } from '../hooks/useListedGroups';
import { LISTED_GROUP_COLUMNS } from '../listedGroupColumns';
import { AdminGroupFilters } from './AdminGroupFilters';

const ALL_GROUPS: GroupSearchRequest = { text: '' };

/** All Groups of NCM, for Admins (spec A3.7 AC1). */
export function AdminGroupsPage() {
  const tableState = useTableState({ id: 'name', desc: false }, ALL_GROUPS);
  const { filters, changeFilters, pageQuery } = tableState;

  return (
    <AdminPage title="Groups">
      <ListTable
        label="Groups"
        columns={LISTED_GROUP_COLUMNS}
        list={useListedGroups(filters, pageQuery)}
        tableState={tableState}
        controls={
          <>
            <TableSearch
              label="Name, callsign or manager"
              onSearch={(text) => {
                changeFilters({ text });
              }}
            />
            <AdminGroupFilters filters={filters} onChange={changeFilters} />
            <ButtonLink variant="secondary" to="/admin/groups/types">
              Group Types, Net Types and Bands
            </ButtonLink>
          </>
        }
      />
    </AdminPage>
  );
}
