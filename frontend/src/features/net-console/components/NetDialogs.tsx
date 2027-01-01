import { CloseNetDialog } from './CloseNetDialog';
import { ComingLaterDialog } from './ComingLaterDialog';
import { NetOperatorsDialog } from './NetOperatorsDialog';

/** Each opens by its address, such as `?operators` (spec A2B.1 AC9). */
export function NetDialogs() {
  return (
    <>
      <ComingLaterDialog name="edit" title="Edit Net" />
      <ComingLaterDialog name="announce" title="Create an Announcement" />
      <NetOperatorsDialog />
      <ComingLaterDialog name="reports" title="ICS Reports" />
      <CloseNetDialog />
    </>
  );
}
