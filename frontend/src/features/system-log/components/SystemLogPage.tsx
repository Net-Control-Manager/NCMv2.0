import { useState } from 'react';
import type { SystemLogSearchRequest } from '../../../api';
import { AdminPage } from '../../../components/AdminPage';
import { Button } from '../../../components/Button';
import { Dialog } from '../../../components/Dialog';
import { ListTable } from '../../../components/ListTable';
import { TableFilter } from '../../../components/TableFilter';
import { TableSearch } from '../../../components/TableSearch';
import { useTableState } from '../../../hooks/useTableState';
import { useSystemLog } from '../hooks/useSystemLog';
import { LOG_COLUMNS } from '../logColumns';
import { LOG_LEVELS } from '../logLevels';
import { LogLineDetails } from './LogLineDetails';

const ALL_LINES: SystemLogSearchRequest = { text: '' };
const LEVEL_OPTIONS = { all: 'All', ...LOG_LEVELS };

export function SystemLogPage() {
  const tableState = useTableState({ id: 'loggedAt', desc: true }, ALL_LINES);
  const { filters, changeFilters, pageQuery } = tableState;
  const [openId, setOpenId] = useState<number>();

  return (
    <AdminPage title="System Activities">
      <ListTable
        label="Log lines"
        columns={LOG_COLUMNS}
        list={useSystemLog(filters, pageQuery)}
        tableState={tableState}
        controls={
          <>
            <TableSearch
              label="Source or text"
              onSearch={(text) => {
                changeFilters({ text });
              }}
            />
            <TableFilter
              label="Level"
              options={LEVEL_OPTIONS}
              value={filters.level ?? 'all'}
              onChange={(level) => {
                changeFilters({ level: level === 'all' ? undefined : level });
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
        title="Log line"
        description="Personal data is never stored here."
        isWide
        isOpen={openId !== undefined}
        onClose={() => {
          setOpenId(undefined);
        }}
      >
        {openId !== undefined && <LogLineDetails id={openId} />}
      </Dialog>
    </AdminPage>
  );
}
