import { useMemo } from 'react';
import { toListedNetTemplate } from '../netTemplateColumns';
import { useNetTemplates } from './useNetTemplates';
import { useRollCalls } from './useRollCalls';

/** The rows for the table of a Group's Net Templates, or undefined while they aren't loaded. */
export function useListedNetTemplates(groupId: string) {
  const { data: netTemplates, error } = useNetTemplates(groupId);
  const { data: rollCalls } = useRollCalls(groupId);
  const rows = useMemo(
    () => netTemplates?.map((entry) => toListedNetTemplate(groupId, entry, rollCalls ?? [])),
    [groupId, netTemplates, rollCalls],
  );
  return { netTemplates, rows, error };
}
