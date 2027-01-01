import { FieldPairs } from '../../../components/FieldPairs';
import { SuggestionField } from '../../../components/SuggestionField';
import { TextField } from '../../../components/TextField';
import type { NetChoices } from '../netTemplateRules';
import { DefaultNetNameField } from './DefaultNetNameField';
import { NetTemplateFrequencies } from './NetTemplateFrequencies';
import { RollCallChoice } from './RollCallChoice';

interface NetTemplateFieldsProps {
  groupId: string;
  choices: NetChoices;
}

/** Everything that someone can enter about a Net Template (spec A3.4 §3.2). */
export function NetTemplateFields({ groupId, choices }: NetTemplateFieldsProps) {
  return (
    <>
      <FieldPairs>
        <TextField name="name" label="Net Template name" autoComplete="off" />
        <SuggestionField
          name="netType"
          label="Net Type"
          hint="Choose one or type your own."
          suggestions={choices.netTypes.map(({ name }) => name)}
        />
      </FieldPairs>
      <DefaultNetNameField />
      <NetTemplateFrequencies bands={choices.bands} />
      <RollCallChoice groupId={groupId} />
    </>
  );
}
