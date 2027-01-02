import { useEffect, useState } from 'react';
import type { FieldValues, Path } from 'react-hook-form';
import type { z } from 'zod';
import { useSchemaForm } from '../../../hooks/useSchemaForm';
import { isConflict } from '../../../lib/problem';

interface VersionedFormOptions<Values extends FieldValues, Name extends Path<Values>> {
  schema: z.ZodType<Values, Values>;
  /** What is saved, as it is loaded now. Keep the same object until something else is loaded. */
  loaded: Values;
  /** What can be changed. Discarding gives the focus to the first one. */
  fields: readonly [Name, ...Name[]];
  /** What counts when two values of a field are compared, if not the whole value. */
  toCompared?: (values: Values) => Partial<Values>;
  /** Returns what is saved then. */
  send: (values: Values) => Promise<Values>;
  /** What is saved after the change to these values was refused, or undefined if it is gone. */
  readLatest: (refused: Values) => Values | undefined;
}

/** After another manager saved first. */
export interface FormConflict<Name extends string> {
  /** What the other manager changed and this one didn't. The form shows it now. */
  takenOver: Name[];
}

/**
 * A form for something that several managers can change. It follows what others save until someone
 * types in it. From then on it keeps the version that the typing is based on, so that NCM refuses
 * to overwrite a change that this manager hasn't seen (spec A3.3 AC6).
 */
export function useVersionedForm<
  Values extends FieldValues & { version: number },
  Name extends Path<Values>,
>({
  schema,
  loaded,
  fields,
  toCompared = (values) => values,
  send,
  readLatest,
}: VersionedFormOptions<Values, Name>) {
  const form = useSchemaForm(schema, loaded as never);
  const { isDirty, isSubmitting } = form.formState;
  const [isSaved, setIsSaved] = useState(false);
  const [conflict, setConflict] = useState<FormConflict<Name>>();

  useEffect(() => {
    // Not while saving: the reset would open the fields, and the answer would replace the typing.
    if (isDirty || isSubmitting) return;
    // What was just saved is here a moment before the page gets it. Don't show the old one again.
    if (loaded.version < form.getValues().version) return;
    form.reset(loaded);
  }, [form, loaded, isDirty, isSubmitting]);

  /** The fields that differ. */
  function findChanged(one: Values, other: Values) {
    const [first, second] = [toCompared(one), toCompared(other)];
    return fields.filter((name) => JSON.stringify(first[name]) !== JSON.stringify(second[name]));
  }

  /** Returns whether what the form has is saved now. */
  async function save(values: Values) {
    try {
      form.reset(await send(values));
      setIsSaved(true);
      setConflict(undefined);
      return true;
    } catch (error) {
      const latest = readLatest(values);
      if (!isConflict(error) || !latest || latest.version === values.version) throw error;
      return takeOver(latest);
    }
  }

  /**
   * What was typed stays. The other fields show what is saved now. Returns whether nothing is left
   * to save, because both typed the same.
   */
  function takeOver(latest: Values) {
    const typed = form.getValues();
    const base = form.formState.defaultValues as Values;
    const changedByOthers = findChanged(base, latest);
    const notSaved = findChanged(typed, latest);
    const ownFields = findChanged(typed, base).filter((name) => notSaved.includes(name));
    const own = Object.fromEntries(ownFields.map((name) => [name, typed[name]]));
    form.reset(latest);
    // Not `setValue`, which doesn't show new rows of an array right after a reset.
    form.reset({ ...latest, ...own }, { keepDefaultValues: true });
    const isSame = ownFields.length === 0;
    setIsSaved(isSame);
    setConflict(
      isSame
        ? undefined
        : { takenOver: changedByOthers.filter((name) => !ownFields.includes(name)) },
    );
    return isSame;
  }

  function discard() {
    // First, because the form forgets its fields for a moment when it is reset.
    form.setFocus(fields[0]);
    form.reset(loaded);
    setConflict(undefined);
  }

  return {
    form,
    save,
    discard,
    findChanged,
    isSaved: isSaved && !isDirty,
    conflict: isDirty ? conflict : undefined,
  };
}
