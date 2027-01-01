import { useGroupTypes } from '../hooks/useGroupTypes';
import { GroupCallsignField } from './GroupCallsignField';
import styles from './GroupInformationFields.module.css';
import { SuggestionField } from './SuggestionField';
import { TextAreaField } from './TextAreaField';
import { TextField } from './TextField';

/** What a Group says about itself. `hasFocus` puts the focus on the first field. */
export function GroupInformationFields({ hasFocus }: { hasFocus?: boolean }) {
  const { data: groupTypes = [] } = useGroupTypes();

  return (
    <>
      <div className={styles.pairs}>
        <TextField name="name" label="Group name" autoComplete="off" autoFocus={hasFocus} />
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
    </>
  );
}
