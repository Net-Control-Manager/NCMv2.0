import { Fragment, type ReactNode, useState } from 'react';
import type { GroupFrequencyResponse } from '../../../api';
import { Button } from '../../../components/Button';
import { useFocusAfterEditing } from '../../../hooks/useFocusAfterEditing';
import { frequencyName } from '../frequencyTexts';
import { FrequencyItem } from './FrequencyItem';

interface EditableFrequencyProps {
  frequency: GroupFrequencyResponse;
  /** In place of the row's content while it is edited. */
  editor: ReactNode;
  /** While another row is edited or something is saved. */
  isLocked: boolean;
  onEdit: () => void;
  /** With the frequency as it was when the question was asked. */
  onRemove: (frequency: GroupFrequencyResponse) => void;
}

/** Asks in the row before the frequency is removed, without a dialog (spec A3.3 AC3). */
export function EditableFrequency({
  frequency,
  editor,
  isLocked,
  onEdit,
  onRemove,
}: EditableFrequencyProps) {
  const [asked, setAsked] = useState<GroupFrequencyResponse>();
  const rowRef = useFocusAfterEditing<HTMLLIElement>(!!asked || !!editor);
  const name = frequencyName(frequency);

  return (
    <FrequencyItem ref={rowRef} frequency={frequency} editor={editor}>
      {/* With keys, or "Remove" would become "Yes, remove it" and keep the focus. */}
      {asked ? (
        <Fragment key="question">
          <Button
            variant="secondary"
            autoFocus
            aria-label={`Keep ${name}`}
            onClick={() => {
              setAsked(undefined);
            }}
          >
            Keep it
          </Button>
          <Button
            variant="danger"
            disabled={isLocked}
            aria-label={`Yes, remove ${name}`}
            onClick={() => {
              setAsked(undefined);
              onRemove(asked);
            }}
          >
            Yes, remove it
          </Button>
        </Fragment>
      ) : (
        <Fragment key="actions">
          <Button
            variant="secondary"
            disabled={isLocked}
            aria-label={`Edit ${name}`}
            onClick={onEdit}
          >
            Edit
          </Button>
          <Button
            variant="secondary"
            disabled={isLocked}
            aria-label={`Remove ${name}`}
            onClick={() => {
              setAsked(frequency);
            }}
          >
            Remove
          </Button>
        </Fragment>
      )}
    </FrequencyItem>
  );
}
