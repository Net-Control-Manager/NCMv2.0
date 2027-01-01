import { type KeyboardEvent, type SyntheticEvent, useId } from 'react';
import { useFormContext } from 'react-hook-form';
import { useTextList } from '../hooks/useTextList';
import { findSame } from '../lib/names';
import { Button } from './Button';
import styles from './ChipsField.module.css';
import { Field } from './Field';
import { StatusMessage } from './StatusMessage';

interface ChipsFieldProps {
  /** The array of the chosen names in the schema of the surrounding `Form`. */
  name: string;
  /** The text field for the next one. Its rule should refuse a text that wasn't added. */
  newName: string;
  label: string;
  hint: string;
  /** What the chosen names are, such as "Chosen Bands". */
  chosenLabel: string;
  suggestions: string[];
  /** Why a name can't be added, or undefined if it can. Capitals don't make a name different. */
  whyNotAdded: (entry: string, entries: string[]) => string | undefined;
  onAdd: (entry: string) => void;
  onRemove: (entry: string) => void;
}

/** Whether the browser put in one of its suggestions. Typing and pasting have other types. */
function isChosenFromList({ nativeEvent }: SyntheticEvent) {
  const { inputType } = nativeEvent as Partial<InputEvent>;
  return !inputType || inputType === 'insertReplacementText';
}

/** Any number of names, chosen from suggestions or typed, each with a button that removes it. */
export function ChipsField({
  name,
  newName,
  label,
  hint,
  chosenLabel,
  suggestions,
  whyNotAdded,
  onAdd,
  onRemove,
}: ChipsFieldProps) {
  const listId = useId();
  const { register, getValues, setFocus } = useFormContext<Record<string, string>>();
  const { entries, isSaving, message, add, remove, removeButtonRef } = useTextList({
    name,
    newName,
    toEntry: (typed) => findSame(suggestions, typed.trim()) ?? typed.trim(),
    whyNotAdded,
    describeAdded: (entry) => `${entry} is added.`,
  });

  function addTyped() {
    const added = add(getValues(newName));
    if (added) onAdd(added);
  }

  function addWithEnter(event: KeyboardEvent) {
    if (event.key !== 'Enter') return;
    // Otherwise Enter would save the form.
    event.preventDefault();
    addTyped();
  }

  return (
    <div className={styles.part}>
      <Field name={newName} label={label} hint={hint}>
        {(fieldProps) => (
          <div className={styles.box}>
            {entries.length > 0 && (
              <ul aria-label={chosenLabel} className={styles.chips}>
                {entries.map((entry) => (
                  <li key={entry} className={styles.chip}>
                    <span className={styles.name}>{entry}</span>
                    <Button
                      ref={removeButtonRef(entry)}
                      variant="secondary"
                      isUnavailable={isSaving}
                      aria-label={`Remove ${entry}`}
                      onClick={() => {
                        remove(entry);
                        onRemove(entry);
                      }}
                    >
                      <span aria-hidden="true">×</span>
                    </Button>
                  </li>
                ))}
              </ul>
            )}
            <div className={styles.newEntry}>
              <input
                {...register(newName, {
                  onChange: (event: SyntheticEvent<HTMLInputElement>) => {
                    const isSuggestion = suggestions.includes(getValues(newName));
                    if (isSuggestion && isChosenFromList(event)) addTyped();
                  },
                })}
                {...fieldProps}
                list={listId}
                autoComplete="off"
                className={styles.input}
                onKeyDown={addWithEnter}
              />
              <Button
                variant="secondary"
                isUnavailable={isSaving}
                onClick={() => {
                  addTyped();
                  setFocus(newName);
                }}
              >
                Add
              </Button>
            </div>
            <datalist id={listId}>
              {suggestions
                .filter((suggestion) => !findSame(entries, suggestion))
                .map((suggestion) => (
                  <option key={suggestion} value={suggestion} />
                ))}
            </datalist>
          </div>
        )}
      </Field>
      <StatusMessage>{message}</StatusMessage>
    </div>
  );
}
