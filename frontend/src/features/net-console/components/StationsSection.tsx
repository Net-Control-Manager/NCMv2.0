import { CompleteListTable } from '../../../components/CompleteListTable';
import { SectionBox } from '../../../components/SectionBox';
import { SAMPLE_ENTRIES } from '../sampleNet';
import { STATION_COLUMNS } from '../stationColumns';
import { SectionTools } from './SectionTools';

export function StationsSection({ isHidden }: { isHidden: boolean }) {
  return (
    <SectionBox title="Active Stations" actions={<SectionTools />} isHidden={isHidden}>
      <CompleteListTable
        label="Active Stations"
        columns={STATION_COLUMNS}
        rows={SAMPLE_ENTRIES}
        initialSort={{ id: 'timeIn', desc: false }}
        emptyText="No Stations have checked in yet."
        hasCards
      />
    </SectionBox>
  );
}
