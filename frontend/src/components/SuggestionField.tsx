import { type ComponentProps, useId } from 'react';
import { TextField } from './TextField';

interface SuggestionFieldProps extends Omit<ComponentProps<typeof TextField>, 'list'> {
  suggestions: string[];
}

/** A text field that offers known entries and accepts any other text too. */
export function SuggestionField({ suggestions, ...fieldProps }: SuggestionFieldProps) {
  const listId = useId();

  return (
    <div>
      <TextField autoComplete="off" {...fieldProps} list={listId} />
      <datalist id={listId}>
        {suggestions.map((suggestion) => (
          <option key={suggestion} value={suggestion} />
        ))}
      </datalist>
    </div>
  );
}
