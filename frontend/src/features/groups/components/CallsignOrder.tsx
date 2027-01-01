import {
  closestCenter,
  DndContext,
  type DragEndEvent,
  KeyboardSensor,
  type Modifier,
  PointerSensor,
  useSensor,
  useSensors,
} from '@dnd-kit/core';
import {
  SortableContext,
  sortableKeyboardCoordinates,
  verticalListSortingStrategy,
} from '@dnd-kit/sortable';
import { type ReactNode, useState } from 'react';
import { useKeepDialogOpen } from '../hooks/useKeepDialogOpen';
import { callsignAnnouncements, MOVING_INSTRUCTIONS } from '../callsignAnnouncements';
import styles from './CallsignOrder.module.css';

interface CallsignOrderProps {
  callsigns: string[];
  /** Puts a callsign to the place of another one. */
  onMove: (callsign: string, other: string) => void;
  /** A `CallsignRow` for each. */
  children: ReactNode;
}

const ONLY_UP_AND_DOWN: Modifier[] = [({ transform }) => ({ ...transform, x: 0 })];

/** Lets the visitor change the order by mouse, touch and keyboard (spec A3.4 AC7). */
export function CallsignOrder({ callsigns, onMove, children }: CallsignOrderProps) {
  const [isMoving, setIsMoving] = useState(false);
  useKeepDialogOpen(isMoving);
  const sensors = useSensors(
    // A press without a movement moves nothing.
    useSensor(PointerSensor, { activationConstraint: { distance: 4 } }),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates }),
  );

  function drop({ active, over }: DragEndEvent) {
    setIsMoving(false);
    if (over && over.id !== active.id) onMove(active.id.toString(), over.id.toString());
  }

  return (
    <DndContext
      sensors={sensors}
      collisionDetection={closestCenter}
      modifiers={ONLY_UP_AND_DOWN}
      accessibility={{
        announcements: callsignAnnouncements(callsigns),
        screenReaderInstructions: { draggable: MOVING_INSTRUCTIONS },
      }}
      onDragStart={() => {
        setIsMoving(true);
      }}
      onDragEnd={drop}
      onDragCancel={() => {
        setIsMoving(false);
      }}
    >
      <SortableContext items={callsigns} strategy={verticalListSortingStrategy}>
        {callsigns.length > 0 && (
          <ol aria-label="Callsigns" className={styles.rows}>
            {children}
          </ol>
        )}
      </SortableContext>
    </DndContext>
  );
}
