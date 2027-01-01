import { useState } from 'react';
import { AdminPage } from '../../../components/AdminPage';
import { ButtonLink } from '../../../components/ButtonLink';
import { ListTable } from '../../../components/ListTable';
import { StatusMessage } from '../../../components/StatusMessage';
import { TableSearch } from '../../../components/TableSearch';
import { useTableState } from '../../../hooks/useTableState';
import { useStationSignIns } from '../hooks/useStationSignIns';
import { SIGN_IN_COLUMNS } from '../signInColumns';
import { RevokeSignIn } from './RevokeSignIn';

const ALL_SIGN_INS = { callsign: '' };

/** The browsers that are signed in with a callsign (spec A2.7 AC18). */
export function StationSignInsPage() {
  const tableState = useTableState({ id: 'lastUsedAt', desc: true }, ALL_SIGN_INS);
  const { filters, changeFilters, pageQuery } = tableState;
  const [message, setMessage] = useState('');

  return (
    <AdminPage title="Callsign sign-ins">
      <StatusMessage>{message}</StatusMessage>
      <ListTable
        label="Callsign sign-ins"
        columns={SIGN_IN_COLUMNS}
        list={useStationSignIns(filters, pageQuery)}
        tableState={tableState}
        controls={
          <>
            <TableSearch
              label="Callsign"
              onSearch={(callsign) => {
                changeFilters({ callsign });
              }}
            />
            <ButtonLink variant="secondary" to="/admin/stations">
              Back to Stations
            </ButtonLink>
          </>
        }
        rowActions={(signIn) => <RevokeSignIn signIn={signIn} onDone={setMessage} />}
      />
    </AdminPage>
  );
}
