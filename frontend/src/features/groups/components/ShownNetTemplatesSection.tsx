import type { GroupResponse } from '../../../api';
import { SectionBox } from '../../../components/SectionBox';
import { useListedNetTemplates } from '../hooks/useListedNetTemplates';
import { useRollCalls } from '../hooks/useRollCalls';
import { openedNetTemplateColumns } from '../netTemplateColumns';
import { rollCallColumns } from '../rollCallColumns';
import { GroupPart } from './GroupPart';
import { ReadOnlyNotice } from './ReadOnlyNotice';
import { ShownEntries } from './ShownEntries';
import { ShownNetTemplate } from './ShownNetTemplate';
import { ShownRollCall } from './ShownRollCall';

interface ShownNetTemplatesSectionProps {
  group: GroupResponse;
  isHidden: boolean;
}

/** `NetTemplatesSection` for an Admin, who can't change any of it (spec A3.7 AC3). */
export function ShownNetTemplatesSection({ group, isHidden }: ShownNetTemplatesSectionProps) {
  const { rows, error } = useListedNetTemplates(group.id);

  return (
    <SectionBox title="Net Templates" isHidden={isHidden}>
      {!group.isDeleted && <ReadOnlyNotice />}
      <ShownEntries
        kindName="Net Template"
        list={{ data: rows, error }}
        columnsFor={openedNetTemplateColumns}
        contentFor={(netTemplate) => <ShownNetTemplate netTemplate={netTemplate} />}
      />
      <GroupPart title="Roll Calls">
        <ShownEntries
          kindName="Roll Call"
          list={useRollCalls(group.id)}
          columnsFor={rollCallColumns}
          contentFor={(rollCall) => <ShownRollCall rollCall={rollCall} />}
        />
      </GroupPart>
    </SectionBox>
  );
}
