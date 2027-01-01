import { useGroupTypes } from '../hooks/useGroupTypes';
import { FrequencyRows } from './FrequencyRows';
import { GroupCallsignField } from './GroupCallsignField';
import { LogoField } from './LogoField';
import { ManagerRows } from './ManagerRows';
import styles from './NewGroupFields.module.css';
import { SuggestionField } from './SuggestionField';
import { TextAreaField } from './TextAreaField';
import { TextField } from './TextField';

/** Everything that someone can enter about a new Group (spec A3.2 AC3). */
export function NewGroupFields() {
  const { data: groupTypes = [] } = useGroupTypes();

  return (
    <>
      <div className={styles.pairs}>
        <TextField name="name" label="Group name" autoComplete="off" autoFocus />
        <GroupCallsignField />
        <SuggestionField
          name="groupType"
          label="Group Type"
          hint="Choose one or type your own."
          suggestions={groupTypes.map(({ name }) => name)}
        />
        <TextField
          name="website"
          label="Website (optional)"
          hint="Such as https://example.org."
          type="url"
          autoComplete="off"
        />
      </div>
      <TextAreaField name="description" label="Description (optional)" rows={3} isProse />
      <LogoField label="Logo (optional)" />
      <FrequencyRows />
      <ManagerRows />
    </>
  );
}
