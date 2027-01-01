import { useState } from 'react';
import type { EmailLogSearchCriteria } from '../../../api';
import { AdminPage } from '../../../components/AdminPage';
import { Button } from '../../../components/Button';
import { Dialog } from '../../../components/Dialog';
import { ListTable } from '../../../components/ListTable';
import { TableFilter } from '../../../components/TableFilter';
import { TableSearch } from '../../../components/TableSearch';
import { useTableState } from '../../../hooks/useTableState';
import { EMAIL_COLUMNS } from '../emailColumns';
import { EMAIL_STATUSES } from '../emailStatuses';
import { useEmailLog } from '../hooks/useEmailLog';
import { LoggedEmail } from './LoggedEmail';

const ALL_EMAILS: EmailLogSearchCriteria = { text: '' };
const STATUS_OPTIONS: Record<string, string> = { all: 'All', ...EMAIL_STATUSES };

export function EmailLogPage() {
  const tableState = useTableState({ id: 'createdAt', desc: true }, ALL_EMAILS);
  const { filters, changeFilters, pageQuery } = tableState;
  const [openId, setOpenId] = useState<string>();

  return (
    <AdminPage title="Emails">
      <ListTable
        label="Emails"
        columns={EMAIL_COLUMNS}
        list={useEmailLog(filters, pageQuery)}
        tableState={tableState}
        controls={
          <>
            <TableSearch
              label="To, subject or template"
              onSearch={(text) => {
                changeFilters({ text });
              }}
            />
            <TableFilter
              label="Status"
              options={STATUS_OPTIONS}
              value={filters.status ?? 'all'}
              onChange={(status) => {
                changeFilters({ status: status === 'all' ? undefined : status });
              }}
            />
          </>
        }
        rowActions={({ id }) => (
          <Button
            variant="secondary"
            onClick={() => {
              setOpenId(id);
            }}
          >
            Open
          </Button>
        )}
      />
      <Dialog
        title="Email"
        description="Codes and links that give access are hidden. Links in the email don't work here."
        isWide
        isOpen={openId !== undefined}
        onClose={() => {
          setOpenId(undefined);
        }}
      >
        {openId !== undefined && <LoggedEmail id={openId} />}
      </Dialog>
    </AdminPage>
  );
}
