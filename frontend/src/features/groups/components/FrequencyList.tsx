import type { GroupFrequencyResponse, GroupResponse } from '../../../api';
import { useUnsavedWork } from '../../../hooks/useUnsavedWork';
import { useFrequencyEditor } from '../hooks/useFrequencyEditor';
import { EditableFrequency } from './EditableFrequency';
import { FrequencyEditor } from './FrequencyEditor';
import { FrequencyListActions } from './FrequencyListActions';
import styles from './GroupFrequencies.module.css';

interface FrequencyListProps {
  group: GroupResponse;
  isRemoving: boolean;
  /** Right after the order was changed, because the buttons for it are gone. */
  isFocusOnOrder: boolean;
  /** Before something is added or changed. */
  onStart: () => void;
  onOrder: () => void;
  onSaved: () => void;
  onRemove: (frequency: GroupFrequencyResponse) => void;
}

export function FrequencyList({
  group,
  isRemoving,
  isFocusOnOrder,
  onStart,
  onOrder,
  onSaved,
  onRemove,
}: FrequencyListProps) {
  const { frequencies } = group;
  const editor = useFrequencyEditor(group, onSaved);
  useUnsavedWork(!!editor.editedId && editor.form.formState.isDirty);
  const fields = <FrequencyEditor editor={editor} frequencies={frequencies} />;

  return (
    <>
      {frequencies.length === 0 && !editor.isAtEnd && <p>No frequencies yet.</p>}
      <ol className={styles.rows} aria-label="Group frequencies">
        {frequencies.map((frequency) => (
          <EditableFrequency
            key={frequency.id}
            frequency={frequency}
            editor={frequency.id === editor.editedId && fields}
            isLocked={!!editor.editedId || isRemoving}
            onEdit={() => {
              onStart();
              editor.startEditing(frequency);
            }}
            onRemove={() => {
              onRemove(frequency);
            }}
          />
        ))}
      </ol>
      {editor.isAtEnd && fields}
      <FrequencyListActions
        count={frequencies.length}
        isEditing={!!editor.editedId}
        isAdding={editor.isAtEnd}
        isFocusOnOrder={isFocusOnOrder}
        onAdd={() => {
          onStart();
          editor.startAdding();
        }}
        onOrder={onOrder}
      />
    </>
  );
}
