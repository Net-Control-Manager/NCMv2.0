import { useState } from 'react';
import type { ListedStationResponse, StationSearchRequest } from '../../../api';
import { AdminPage } from '../../../components/AdminPage';
import { ButtonLink } from '../../../components/ButtonLink';
import { ListTable } from '../../../components/ListTable';
import { RecentLoginDialog } from '../../../components/RecentLoginDialog';
import { StatusMessage } from '../../../components/StatusMessage';
import { TableSearch } from '../../../components/TableSearch';
import { useTableState } from '../../../hooks/useTableState';
import { useStationNamesEditor } from '../hooks/useStationNamesEditor';
import { useStations } from '../hooks/useStations';
import { STATION_COLUMNS } from '../stationColumns';
import { StationDialog } from './StationDialog';
import { StationFilters } from './StationFilters';
import { StationLocationDialog } from './StationLocationDialog';
import { StationRowActions } from './StationRowActions';

const ALL_STATIONS: StationSearchRequest = { text: '' };

export function StationsPage() {
  const tableState = useTableState({ id: 'callsign', desc: false }, ALL_STATIONS);
  const { filters, changeFilters, pageQuery } = tableState;
  const { editNames, rowEditor, recentLoginDialog } = useStationNamesEditor();
  // Not in the row: a Station may leave the list with the change.
  const [managedStation, setManagedStation] = useState<ListedStationResponse>();
  const [locatedStation, setLocatedStation] = useState<ListedStationResponse>();
  const [message, setMessage] = useState('');

  return (
    <AdminPage title="Stations">
      <StatusMessage>{message}</StatusMessage>
      <ListTable
        label="Stations"
        columns={STATION_COLUMNS}
        list={useStations(filters, pageQuery)}
        tableState={tableState}
        rowEditor={rowEditor}
        controls={
          <>
            <TableSearch
              label="Callsign or name"
              onSearch={(text) => {
                changeFilters({ text });
              }}
            />
            <StationFilters filters={filters} onChange={changeFilters} />
            <ButtonLink variant="secondary" to="/admin/stations/sign-ins">
              Callsign sign-ins
            </ButtonLink>
          </>
        }
        rowActions={(station) => (
          <StationRowActions
            station={station}
            onEdit={() => {
              editNames(station);
            }}
            onShowLocation={() => {
              setLocatedStation(station);
            }}
            onManage={() => {
              setMessage('');
              setManagedStation(station);
            }}
          />
        )}
      />
      {managedStation && (
        <StationDialog
          station={managedStation}
          onDone={setMessage}
          onClose={() => {
            setManagedStation(undefined);
          }}
        />
      )}
      {locatedStation && (
        <StationLocationDialog
          station={locatedStation}
          onClose={() => {
            setLocatedStation(undefined);
          }}
        />
      )}
      <RecentLoginDialog {...recentLoginDialog} />
    </AdminPage>
  );
}
