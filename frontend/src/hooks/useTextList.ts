import { useRef, useState } from 'react';
import { useController, useFormContext } from 'react-hook-form';

interface TextListOptions {
  /** The array of texts in the schema of the surrounding `Form`. */
  name: string;
  /** The field for the next one. */
  newName: string;
  /** What is added for something typed. */
  toEntry: (typed: string) => string;
  /** Why an entry can't be added, or undefined if it can. */
  whyNotAdded: (entry: string, entries: string[]) => string | undefined;
  /** What screen readers hear about an added one. Places start at 1. */
  describeAdded: (entry: string, place: number) => string;
}

/** A list of different texts in a form, with a field that adds one at its end. */
export function useTextList({
  name,
  newName,
  toEntry,
  whyNotAdded,
  describeAdded,
}: TextListOptions) {
  const { control, formState, setError, setFocus, setValue, clearErrors } =
    useFormContext<Record<string, string | string[]>>();
  const { field } = useController({ control, name });
  const entries = field.value as string[];
  const [message, setMessage] = useState('');
  const removeButtons = useRef(new Map<string, HTMLButtonElement>());

  /** Returns the added entry, or undefined if it couldn't be added. */
  function add(typed: string) {
    if (formState.isSubmitting) return;
    const entry = toEntry(typed);
    const problem = whyNotAdded(entry, entries);
    if (problem) {
      setError(newName, { message: problem });
      return;
    }
    field.onChange([...entries, entry]);
    setValue(newName, '');
    clearErrors(newName);
    setMessage(describeAdded(entry, entries.length + 1));
    return entry;
  }

  /** Keeps the focus near the removed one, so that several can be removed in a row. */
  function remove(entry: string) {
    const index = entries.indexOf(entry);
    const neighbor = entries[index + 1] ?? entries[index - 1];
    if (neighbor) removeButtons.current.get(neighbor)?.focus();
    else setFocus(newName);
    field.onChange(entries.filter((other) => other !== entry));
    setMessage(`${entry} is removed.`);
  }

  /** For a new order. */
  function change(changed: string[]) {
    field.onChange(changed);
    setMessage('');
  }

  /** The ref of the button that removes an entry. */
  function removeButtonRef(entry: string) {
    return (button: HTMLButtonElement | null) => {
      if (button) removeButtons.current.set(entry, button);
      else removeButtons.current.delete(entry);
    };
  }

  return {
    entries,
    isSaving: formState.isSubmitting,
    message,
    add,
    remove,
    change,
    removeButtonRef,
  };
}
