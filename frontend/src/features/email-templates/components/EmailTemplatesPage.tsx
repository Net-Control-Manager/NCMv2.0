import { AdminPage } from '../../../components/AdminPage';
import { ButtonLink } from '../../../components/ButtonLink';
import { ListTable } from '../../../components/ListTable';
import { TableSearch } from '../../../components/TableSearch';
import { useTableState } from '../../../hooks/useTableState';
import { useEmailTemplates } from '../hooks/useEmailTemplates';
import { TEMPLATE_COLUMNS } from '../templateColumns';

const ALL_TEMPLATES = { text: '' };

export function EmailTemplatesPage() {
  const tableState = useTableState({ id: 'templateKey', desc: false }, ALL_TEMPLATES);
  const { filters, changeFilters, pageQuery } = tableState;

  return (
    <AdminPage title="Email Templates">
      <ListTable
        label="Email templates"
        columns={TEMPLATE_COLUMNS}
        list={useEmailTemplates(filters, pageQuery)}
        tableState={tableState}
        controls={
          <>
            <TableSearch
              label="Name, description or subject"
              onSearch={(text) => {
                changeFilters({ text });
              }}
            />
            <ButtonLink variant="secondary" to="/admin/config/emails/layout">
              Edit the layout of all emails
            </ButtonLink>
          </>
        }
        rowActions={({ templateKey }) => (
          <ButtonLink variant="secondary" to={`/admin/config/emails/${templateKey}`}>
            Edit
          </ButtonLink>
        )}
      />
    </AdminPage>
  );
}
