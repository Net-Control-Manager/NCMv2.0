import { FrequencyRows } from './FrequencyRows';
import { GroupInformationFields } from './GroupInformationFields';
import { LogoField } from './LogoField';
import { ManagerRows } from './ManagerRows';

/** Everything that someone can enter about a new Group (spec A3.2 AC3). */
export function NewGroupFields() {
  return (
    <>
      <GroupInformationFields hasFocus />
      <LogoField label="Logo (optional)" />
      <FrequencyRows />
      <ManagerRows />
    </>
  );
}
