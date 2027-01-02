import type { GroupResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { ButtonLink } from '../../../components/ButtonLink';
import { SectionBox } from '../../../components/SectionBox';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { NEW_NET_TEMPLATE, netTemplatePath } from '../groupSections';
import { GroupPart } from './GroupPart';
import { NetTemplateList } from './NetTemplateList';
import { RollCallList } from './RollCallList';

interface NetTemplatesSectionProps {
  group: GroupResponse;
  isHidden: boolean;
}

/** The Net Templates and the Roll Calls of a Group (spec A3.4 §3.1). */
export function NetTemplatesSection({ group, isHidden }: NetTemplatesSectionProps) {
  const groupId = group.id;
  const { isOpen, open, close } = useDialogAddress('new-roll-call');

  return (
    <SectionBox
      title="Net Templates"
      isHidden={isHidden}
      actions={
        <>
          <Button variant="secondary" onClick={open}>
            Create New Roll Call <span aria-hidden="true">+</span>
          </Button>
          <ButtonLink to={netTemplatePath(groupId, NEW_NET_TEMPLATE)}>
            Create New Net Template <span aria-hidden="true">+</span>
          </ButtonLink>
        </>
      }
    >
      <p>A Net Template has the settings that a net of the Group starts with.</p>
      <NetTemplateList groupId={groupId} />
      <GroupPart title="Roll Calls">
        <p>A Roll Call is a list of callsigns to put into a net in this order.</p>
        <RollCallList groupId={groupId} isCreating={isOpen && !isHidden} onStopCreating={close} />
      </GroupPart>
    </SectionBox>
  );
}
