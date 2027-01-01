import { useQueryClient } from '@tanstack/react-query';
import { useSensitiveAction } from '../../../hooks/useSensitiveAction';
import { PORTAL_QUERY_KEY } from '../../../lib/portalQueries';

/** The lists of Stations and of callsign sign-ins, because a Station that ends also ends those. */
export const STATIONS_QUERY_KEY = [...PORTAL_QUERY_KEY, 'stations'];

/**
 * Something an Admin does with a Station. The lists are loaded again also if it is refused: often
 * someone else changed the Station first, and the next try needs its new version.
 */
export function useStationAction<Variables = void, Result extends object = object>(
  action: (variables: Variables) => Promise<Result>,
) {
  const queryClient = useQueryClient();
  return useSensitiveAction(async (variables: Variables) => {
    try {
      return await action(variables);
    } finally {
      await queryClient.invalidateQueries({ queryKey: STATIONS_QUERY_KEY });
    }
  });
}
