import type { GroupResponse, NamedEntryResponse } from '../../../api';
import { useBands } from '../../../hooks/useBands';
import { isSameName } from '../../../lib/names';
import type { NetChoices, NetEntry } from '../netTemplateRules';
import { useNetTemplates } from './useNetTemplates';
import { useNetTypes } from './useNetTypes';
import { useRollCalls } from './useRollCalls';

/** The first one with each name. */
const onePerName = (entries: NetEntry[]) =>
  entries.filter(
    ({ name }, index) => entries.findIndex((other) => isSameName(other.name, name)) === index,
  );

/** An entry that an Admin removed stays only where it is used (spec A3.7 AC5). */
const withoutRemoved = (entries: NamedEntryResponse[]) =>
  entries.filter(({ isRemoved }) => !isRemoved);

/**
 * What can be chosen for a Net Template: first what it has already, then the User's own and the
 * default entries, then what the Group uses elsewhere (spec A3.4 AC9).
 *
 * @param netTemplateId of the one that is edited, if it exists
 */
export function useNetChoices(group: GroupResponse, netTemplateId?: string): NetChoices {
  const { data: netTemplates = [] } = useNetTemplates(group.id);
  const { data: rollCalls = [] } = useRollCalls(group.id);
  const { data: bands = [] } = useBands();
  const { data: netTypes = [] } = useNetTypes();
  const edited = netTemplates.filter(({ id }) => id === netTemplateId);

  const bandsOf = (templates: typeof netTemplates) =>
    templates.flatMap((template) => [
      ...template.bands,
      ...template.frequencies.map(({ band }) => band),
    ]);

  return {
    netTypes: onePerName([
      ...edited.map(({ netType }) => netType),
      ...netTypes,
      ...withoutRemoved(netTemplates.map(({ netType }) => netType)),
    ]),
    bands: onePerName([
      ...bandsOf(edited),
      ...bands,
      ...withoutRemoved(bandsOf(netTemplates)),
      ...group.frequencies
        .filter(({ isBandRemoved }) => !isBandRemoved)
        .map(({ bandId, bandName }) => ({ id: bandId, name: bandName })),
    ]),
    rollCalls,
  };
}
