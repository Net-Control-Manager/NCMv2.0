import type { ListedStationResponse } from '../../api';

/** For each thing an Admin can do with a Station. */
export interface StationActionProps {
  station: ListedStationResponse;
  /** Gets what to tell the Admin afterwards. */
  onDone: (message: string) => void;
}
