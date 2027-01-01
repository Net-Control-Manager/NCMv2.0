import { CompleteListTable } from '../../../components/CompleteListTable';
import { SectionBox } from '../../../components/SectionBox';
import { SAMPLE_TIMELINE } from '../sampleNet';
import { TIMELINE_COLUMNS } from '../timelineColumns';
import { SectionTools } from './SectionTools';

export function TimelineSection({ isHidden }: { isHidden: boolean }) {
  return (
    <SectionBox title="Net Timeline" actions={<SectionTools />} isHidden={isHidden}>
      <CompleteListTable
        label="Net Timeline"
        columns={TIMELINE_COLUMNS}
        rows={SAMPLE_TIMELINE}
        initialSort={{ id: 'enteredAt', desc: false }}
        emptyText="Nothing has happened yet."
        hasCards
      />
    </SectionBox>
  );
}
