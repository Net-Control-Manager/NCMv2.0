import type { GroupResponse } from '../../../api';
import { FactList } from '../../../components/FactList';
import { SectionBox } from '../../../components/SectionBox';
import { GroupFrequencies } from './GroupFrequencies';
import { GroupLogo } from './GroupLogo';
import { GroupNamesForm } from './GroupNamesForm';
import { GroupPart } from './GroupPart';
import { ReadOnlyNotice } from './ReadOnlyNotice';
import { ShownFrequencies } from './ShownFrequencies';
import { ShownText } from './ShownText';

interface AdminInformationSectionProps {
  group: GroupResponse;
  isHidden: boolean;
}

/** An Admin changes only what identifies the Group, and its frequencies (spec A3.7 AC2, AC3). */
export function AdminInformationSection({ group, isHidden }: AdminInformationSectionProps) {
  const { name, callsign, groupType, website, description, logoVersion, isDeleted } = group;

  return (
    <SectionBox title="Group Information" isHidden={isHidden}>
      {isDeleted ? (
        <FactList
          facts={[
            ['Group name', name],
            ['Callsign', callsign],
            ['Group Type', groupType],
          ]}
        />
      ) : (
        <GroupNamesForm group={group} />
      )}
      <GroupPart title="Group frequencies">
        {isDeleted ? (
          <ShownFrequencies frequencies={group.frequencies} />
        ) : (
          <GroupFrequencies group={group} />
        )}
      </GroupPart>
      <GroupPart title="Website, description and logo">
        {!isDeleted && <ReadOnlyNotice />}
        <FactList
          facts={[
            ['Website', website || 'None'],
            ['Logo', logoVersion ? <GroupLogo group={group} /> : 'None'],
            ['Description', description ? <ShownText>{description}</ShownText> : 'None'],
          ]}
        />
      </GroupPart>
    </SectionBox>
  );
}
