import { type ReactNode, useMemo, useState } from 'react';
import { Dialog } from '../../../components/Dialog';
import type { TableColumn } from '../../../lib/tableFeatures';
import { EntryTable } from './EntryTable';

interface ShownEntriesProps<Entry extends { id: string; name: string }> {
  /** What kind of entry it is, such as "Roll Call". */
  kindName: string;
  list: { data: Entry[] | undefined; error: unknown };
  /** As for `EntryList`. */
  columnsFor: (onOpen: (entry: Entry) => void) => TableColumn<Entry>[];
  /** What the dialog shows of an entry. */
  contentFor: (entry: Entry) => ReactNode;
}

/** `EntryList` for someone who can only look: a dialog shows everything of an entry. */
export function ShownEntries<Entry extends { id: string; name: string }>({
  kindName,
  list,
  columnsFor,
  contentFor,
}: ShownEntriesProps<Entry>) {
  const [opened, setOpened] = useState<Entry>();
  const columns = useMemo(() => columnsFor(setOpened), [columnsFor]);

  return (
    <>
      <EntryTable kindName={kindName} list={list} columns={columns} />
      {opened && (
        <Dialog
          title={opened.name}
          description={`${kindName}, read-only`}
          isWide
          isOpen
          onClose={() => {
            setOpened(undefined);
          }}
        >
          {contentFor(opened)}
        </Dialog>
      )}
    </>
  );
}
