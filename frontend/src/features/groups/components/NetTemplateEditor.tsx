import { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router';
import type { GroupResponse, NetTemplateResponse } from '../../../api';
import { ErrorMessage } from '../../../components/ErrorMessage';
import { Form } from '../../../components/Form';
import { useUnsavedWork, useUnsavedWorkOfPage } from '../../../hooks/useUnsavedWork';
import type { ArrivalState } from '../arrivalMessage';
import { frequencyText } from '../frequencyTexts';
import { groupSectionPath } from '../groupSections';
import { type NetTemplateField, useNetTemplateForm } from '../hooks/useNetTemplateForm';
import { useRollCalls } from '../hooks/useRollCalls';
import type { NetTemplateValues } from '../netTemplateRules';
import { ConflictNotice } from './ConflictNotice';
import { NetTemplateFields } from './NetTemplateFields';

const FIELD_LABELS = {
  name: 'Net Template name',
  defaultNetName: 'Default net name',
  netType: 'Net Type',
  bands: 'Net Bands',
  frequencies: 'Net Frequencies',
  rollCallId: 'Roll Call',
};

interface NetTemplateEditorProps {
  group: GroupResponse;
  /** The one to change, as it was last loaded. Without it, a new one is created. */
  netTemplate?: NetTemplateResponse;
  /** Whether another manager deleted it meanwhile. */
  isGone: boolean;
}

/** The form for one Net Template. After saving, it goes back to the list (spec A3.4 AC2). */
export function NetTemplateEditor({ group, netTemplate, isGone }: NetTemplateEditorProps) {
  const navigate = useNavigate();
  const isOpen = useRef(false);
  const { forgetAll } = useUnsavedWorkOfPage();
  const { data: rollCalls = [] } = useRollCalls(group.id);
  const { form, save, discard, findChanged, conflict, choices } = useNetTemplateForm({
    group,
    netTemplate,
    isGone,
    onSaved: async ({ name }) => {
      // Whoever left while it was being saved stays where they are now.
      if (!isOpen.current) return;
      forgetAll();
      const state: ArrivalState = { arrivalMessage: `The Net Template “${name}” is saved.` };
      await navigate(groupSectionPath(group.id, 'templates'), { replace: true, state });
    },
  });
  const { isDirty, isSubmitting } = form.formState;
  useUnsavedWork(isDirty);

  useEffect(() => {
    isOpen.current = true;
    return () => {
      isOpen.current = false;
    };
  }, []);

  /** What is saved in a field, for the message about a conflict. */
  function describe(field: NetTemplateField, saved: NetTemplateValues) {
    if (field === 'bands') return saved.bands.join(', ');
    if (field === 'rollCallId') {
      return rollCalls.find(({ id }) => id === saved.rollCallId)?.name ?? '';
    }
    if (field !== 'frequencies') return saved[field];
    return saved.frequencies.map((row) => frequencyText({ ...row, bandName: row.band })).join('\n');
  }

  const saveLabel = netTemplate && !isGone ? 'Save Net Template' : 'Create Net Template';
  return (
    <Form form={form} onSubmit={save} submitLabel={isSubmitting ? 'Saving…' : saveLabel} isWide>
      <NetTemplateFields groupId={group.id} choices={choices} />
      {isGone && (
        <ErrorMessage>
          Another manager deleted this Net Template. You can create it anew with what you have here.
        </ErrorMessage>
      )}
      {conflict && !isGone && (
        <ConflictNotice
          subject="this Net Template"
          conflict={conflict}
          labels={FIELD_LABELS}
          describe={describe}
          findChanged={findChanged}
          onDiscard={discard}
        />
      )}
    </Form>
  );
}
