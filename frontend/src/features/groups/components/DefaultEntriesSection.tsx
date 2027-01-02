import { type DefaultEntryResponse, removeDefaultEntry } from '../../../api';
import { Button } from '../../../components/Button';
import { SectionBox } from '../../../components/SectionBox';
import { useDialogAddress } from '../../../hooks/useDialogAddress';
import { defaultEntryColumns } from '../defaultEntryColumns';
import type { DefaultEntryKind } from '../defaultEntryKinds';
import { useDefaultEntries } from '../hooks/useDefaultEntries';
import { DefaultEntryDialog } from './DefaultEntryDialog';
import { EntryList } from './EntryList';

interface DefaultEntriesSectionProps {
  entryKind: DefaultEntryKind;
  isHidden: boolean;
}

/** The default Group Types, Net Types or Bands. */
export function DefaultEntriesSection({ entryKind, isHidden }: DefaultEntriesSectionProps) {
  const { kind, name: kindName, label, dialogName, usedBy } = entryKind;
  const { isOpen, open, close } = useDialogAddress(dialogName);

  return (
    <SectionBox
      title={label}
      isHidden={isHidden}
      actions={
        <Button variant="secondary" onClick={open}>
          Create New {kindName} <span aria-hidden="true">+</span>
        </Button>
      }
    >
      <EntryList
        kindName={kindName}
        list={useDefaultEntries(entryKind)}
        columnsFor={defaultEntryColumns}
        initialSort={{ id: 'place', desc: false }}
        removal={{ verb: 'Remove', done: 'removed' }}
        remove={({ id: entryId, version }: DefaultEntryResponse) =>
          removeDefaultEntry({ path: { entryId }, query: { kind, version } })
        }
        describeRemoval={({ name }) =>
          `“${name}” stays where ${usedBy} already use it, but nobody can choose it any more. You can't bring it back, only create a new one with the same name.`
        }
        isCreating={isOpen && !isHidden}
        onStopCreating={close}
        dialogFor={(dialog) => <DefaultEntryDialog {...dialog} entryKind={entryKind} />}
      />
    </SectionBox>
  );
}
