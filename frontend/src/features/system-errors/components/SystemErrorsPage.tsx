import { useState } from 'react';
import type { SystemErrorSearchRequest } from '../../../api';
import { AdminPage } from '../../../components/AdminPage';
import { Button } from '../../../components/Button';
import { Dialog } from '../../../components/Dialog';
import { ListTable } from '../../../components/ListTable';
import { TableSearch } from '../../../components/TableSearch';
import { useSystemErrors } from '../../../hooks/useSystemErrors';
import { useTableState } from '../../../hooks/useTableState';
import { LIVE_REFRESH } from '../../../lib/portalQueries';
import { ERROR_COLUMNS } from '../errorColumns';
import { ErrorFilters } from './ErrorFilters';
import { SolveErrorDialog } from './SolveErrorDialog';
import { SystemErrorDetails } from './SystemErrorDetails';

const OPEN_ERRORS: SystemErrorSearchRequest = { text: '', isSolved: false };

/** The dialogs are not in the rows, because a refresh can move a row to another page. */
export function SystemErrorsPage() {
  const tableState = useTableState({ id: 'lastAt', desc: true }, OPEN_ERRORS);
  const { filters, changeFilters, pageQuery } = tableState;
  const [openId, setOpenId] = useState<number>();
  const [idToSolve, setIdToSolve] = useState<number>();

  return (
    <AdminPage title="Errors">
      <ListTable
        label="Errors"
        columns={ERROR_COLUMNS}
        list={useSystemErrors(filters, pageQuery, LIVE_REFRESH)}
        tableState={tableState}
        controls={
          <>
            <TableSearch
              label="Where or details"
              onSearch={(text) => {
                changeFilters({ text });
              }}
            />
            <ErrorFilters filters={filters} onChange={changeFilters} />
          </>
        }
        rowActions={({ id, isSolved }) => (
          <>
            <Button
              variant="secondary"
              onClick={() => {
                setOpenId(id);
              }}
            >
              Open
            </Button>
            {!isSolved && (
              <Button
                variant="secondary"
                onClick={() => {
                  setIdToSolve(id);
                }}
              >
                Mark as solved
              </Button>
            )}
          </>
        )}
      />
      <Dialog
        title="Error"
        description="Personal data is never stored here."
        isWide
        isOpen={openId !== undefined}
        onClose={() => {
          setOpenId(undefined);
        }}
      >
        {openId !== undefined && <SystemErrorDetails id={openId} />}
      </Dialog>
      <SolveErrorDialog
        id={idToSolve}
        onClose={() => {
          setIdToSolve(undefined);
        }}
      />
    </AdminPage>
  );
}
