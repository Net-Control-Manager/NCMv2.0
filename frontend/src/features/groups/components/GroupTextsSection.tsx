import type { GroupResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { SectionBox } from '../../../components/SectionBox';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { CLOSING, PREAMBLE } from '../groupTextKinds';
import { GroupPart } from './GroupPart';
import { GroupTextList } from './GroupTextList';

interface GroupTextsSectionProps {
  group: GroupResponse;
  isHidden: boolean;
}

/** The Preambles and the Closings of a Group (spec A3.5 §3.1). */
export function GroupTextsSection({ group, isHidden }: GroupTextsSectionProps) {
  const groupId = group.id;
  const newPreamble = useDialogAddress('new-preamble');
  const newClosing = useDialogAddress('new-closing');

  return (
    <SectionBox
      title="Preambles & Closings"
      isHidden={isHidden}
      actions={
        <>
          <Button variant="secondary" onClick={newPreamble.open}>
            Create New Preamble <span aria-hidden="true">+</span>
          </Button>
          <Button variant="secondary" onClick={newClosing.open}>
            Create New Closing <span aria-hidden="true">+</span>
          </Button>
        </>
      }
    >
      <p>These are texts for the Net Control Operator to read aloud.</p>
      <GroupPart title="Preambles">
        <p>For the start of a net.</p>
        <GroupTextList
          kind={PREAMBLE}
          groupId={groupId}
          isCreating={newPreamble.isOpen && !isHidden}
          onStopCreating={newPreamble.close}
        />
      </GroupPart>
      <GroupPart title="Closings">
        <p>For the end of a net.</p>
        <GroupTextList
          kind={CLOSING}
          groupId={groupId}
          isCreating={newClosing.isOpen && !isHidden}
          onStopCreating={newClosing.close}
        />
      </GroupPart>
    </SectionBox>
  );
}
