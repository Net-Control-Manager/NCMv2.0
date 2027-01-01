import { useState } from 'react';
import { z } from 'zod';
import {
  changeStationNames,
  type ChangeStationNamesData,
  type ListedStationResponse,
} from '../../../api';
import { useRowEditor } from '../../../hooks/useRowEditor';
import { useStationAction } from './useStationAction';

const nameRule = z.string().trim().max(100, 'Enter at most 100 characters.');
const namesSchema = z.object({ firstName: nameRule, lastName: nameRule });

/** Edits the names of a Station in the table (spec A2.7 AC14). */
export function useStationNamesEditor() {
  // As it was when editing started, so a change made meanwhile is noticed.
  const [station, setStation] = useState<ListedStationResponse>();
  const { mutateAsync: save, recentLoginDialog } = useStationAction(
    (request: Pick<ChangeStationNamesData, 'path' | 'body'>) => changeStationNames(request),
  );

  const { startEditing, rowEditor } = useRowEditor(
    namesSchema,
    async (id, { firstName, lastName }) =>
      station &&
      save({
        path: { id: Number(id) },
        body: {
          changedFirstName: changedName(firstName, station.licenseFirstName),
          changedLastName: changedName(lastName, station.licenseLastName),
          version: station.version,
        },
      }),
  );

  return {
    editNames: (edited: ListedStationResponse) => {
      setStation(edited);
      startEditing(edited.id, {
        firstName: edited.firstName ?? '',
        lastName: edited.lastName ?? '',
      });
    },
    rowEditor,
    recentLoginDialog,
  };
}

/** The FCC's own name isn't a changed one: it must still follow the license. */
function changedName(name: string, licenseName: string | undefined) {
  return name === licenseName ? undefined : name;
}
