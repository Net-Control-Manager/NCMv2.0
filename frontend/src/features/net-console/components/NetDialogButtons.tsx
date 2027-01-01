import { BarActions } from '../../../components/BarActions';
import { NetDialogButton } from './NetDialogButton';

export function NetDialogButtons() {
  return (
    <BarActions aria-label="Net actions">
      <NetDialogButton name="edit" icon="edit" label="Edit" />
      <NetDialogButton name="announce" icon="announce" label="Announce" />
      <NetDialogButton name="operators" icon="operators" label="Operators" />
      <NetDialogButton name="reports" icon="reports" label="Reports" />
      <NetDialogButton name="close" icon="close" label="Close" />
    </BarActions>
  );
}
