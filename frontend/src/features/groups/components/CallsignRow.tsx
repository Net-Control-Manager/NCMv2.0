import { useSortable } from '@dnd-kit/sortable';
import type { Ref } from 'react';
import { Button } from '../../../components/Button';
import { Icon } from '../../../components/Icon';
import styles from './CallsignRow.module.css';

interface CallsignRowProps {
  callsign: string;
  place: number;
  /** While the Roll Call is being saved. */
  isReadOnly: boolean;
  removeButtonRef: Ref<HTMLButtonElement>;
  onRemove: () => void;
}

/** One callsign, with a handle to move it. Use it in a `CallsignOrder`. */
export function CallsignRow({
  callsign,
  place,
  isReadOnly,
  removeButtonRef,
  onRemove,
}: CallsignRowProps) {
  const {
    attributes,
    listeners,
    setNodeRef,
    setActivatorNodeRef,
    transform,
    transition,
    isDragging,
  } = useSortable({
    id: callsign,
    disabled: isReadOnly,
    attributes: { roleDescription: 'handle for moving' },
  });

  return (
    <li
      ref={setNodeRef}
      className={[styles.row, isDragging && styles.moving].filter(Boolean).join(' ')}
      style={{
        transform: transform ? `translate3d(0, ${transform.y.toString()}px, 0)` : undefined,
        transition,
      }}
    >
      <span className={styles.handle}>
        <Button
          ref={setActivatorNodeRef}
          variant="secondary"
          aria-label={`Move ${callsign}, place ${place.toString()}`}
          {...attributes}
          {...listeners}
        >
          <Icon name="move" />
        </Button>
      </span>
      <span className={styles.place}>{place}</span>
      <span className={styles.callsign}>{callsign}</span>
      <Button
        ref={removeButtonRef}
        variant="secondary"
        isUnavailable={isReadOnly}
        aria-label={`Remove ${callsign}`}
        onClick={onRemove}
      >
        <span aria-hidden="true">×</span>
      </Button>
    </li>
  );
}
