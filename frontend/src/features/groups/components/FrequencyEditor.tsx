import { useEffect } from 'react';
import type { GroupFrequencyResponse } from '../../../api';
import { ChoicesProblem } from '../../../components/ChoicesProblem';
import { Button } from '../../../components/Button';
import { ErrorMessage } from '../../../components/ErrorMessage';
import { Form } from '../../../components/Form';
import { FrequencyFields } from '../../../components/FrequencyFields';
import { OtherActions } from '../../../components/OtherActions';
import { useBands } from '../../../hooks/useBands';
import type { FrequencyEditorState } from '../hooks/useFrequencyEditor';
import styles from './FrequencyEditor.module.css';

interface FrequencyEditorProps {
  editor: FrequencyEditorState;
  /** Of the Group. They may use Bands that another manager typed. */
  frequencies: GroupFrequencyResponse[];
}

/** The fields of a frequency in place of its row (spec A3.3 AC3). */
export function FrequencyEditor({ editor, frequencies }: FrequencyEditorProps) {
  const { form, isGone, save, stop } = editor;
  const bands = useBands();
  const savedBandId = form.formState.defaultValues?.bandId;
  // A Band that an Admin removed can stay, but can't be chosen for another frequency (A3.7 AC5).
  const usedBands = frequencies
    .filter(({ bandId, isBandRemoved }) => !isBandRemoved || bandId === savedBandId)
    .map(({ bandId, bandName }) => ({ id: bandId, name: bandName }));
  const { setFocus } = form;

  // The button that opened it is gone.
  useEffect(() => {
    setFocus('bandId');
  }, [setFocus]);

  return (
    <div>
      <Form form={form} onSubmit={save} submitLabel="Save frequency" isWide>
        {isGone && (
          <ErrorMessage>
            Someone else removed this frequency. If you save it, it is added again.
          </ErrorMessage>
        )}
        <div className={styles.fields}>
          <FrequencyFields bands={[...usedBands, ...(bands.data ?? [])]} />
        </div>
        <ChoicesProblem choices={bands} name="Bands" />
      </Form>
      <OtherActions>
        <Button variant="secondary" disabled={form.formState.isSubmitting} onClick={stop}>
          Cancel
        </Button>
      </OtherActions>
    </div>
  );
}
