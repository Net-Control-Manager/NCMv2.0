import { useQueryClient } from '@tanstack/react-query';
import { useMemo } from 'react';
import {
  changeNetTemplate,
  createNetTemplate,
  type GroupResponse,
  type NetTemplateResponse,
} from '../../../api';
import { useGroupAccess } from '../../../hooks/useGroupAccess';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { readProblem } from '../../../lib/problem';
import {
  isEmptyFrequency,
  netTemplateSchema,
  toNetTemplateRequest,
  toNetTemplateValues,
  type NetTemplateValues,
} from '../netTemplateRules';
import { useNetChoices } from './useNetChoices';
import { netTemplatesQuery } from './useNetTemplates';
import { useVersionedForm } from './useVersionedForm';

const FIELDS = ['name', 'defaultNetName', 'netType', 'bands', 'frequencies', 'rollCallId'] as const;

export type NetTemplateField = (typeof FIELDS)[number];

interface NetTemplateFormOptions {
  group: GroupResponse;
  /** The one to change, as it was last loaded. Without it, a new one is created. */
  netTemplate?: NetTemplateResponse;
  /** Whether another manager deleted it meanwhile. Saving then creates it anew. */
  isGone: boolean;
  onSaved: (values: NetTemplateValues) => Promise<void>;
}

/** The form for one Net Template. If someone else changed it first, everything typed stays. */
export function useNetTemplateForm({
  group,
  netTemplate,
  isGone,
  onSaved,
}: NetTemplateFormOptions) {
  const queryClient = useQueryClient();
  const groupId = group.id;
  const { queryKey } = netTemplatesQuery(useGroupAccess(), groupId);
  const choices = useNetChoices(group, netTemplate?.id);
  const { mutateAsync } = useGroupChange(async (values: NetTemplateValues) => {
    const body = toNetTemplateRequest(values, choices);
    const { data } =
      netTemplate && !isGone
        ? await changeNetTemplate({
            path: { groupId, netTemplateId: netTemplate.id },
            query: { version: values.version },
            body,
          })
        : await createNetTemplate({ path: { groupId }, body });
    return toNetTemplateValues(data);
  });
  const readAll = () => queryClient.getQueryData(queryKey);
  const findLatest = () => readAll()?.find(({ id }) => id === netTemplate?.id);

  const versionedForm = useVersionedForm({
    schema: netTemplateSchema,
    loaded: useMemo(() => toNetTemplateValues(netTemplate), [netTemplate]),
    fields: FIELDS,
    // A row that was only added says nothing that could get lost.
    toCompared: (values) => ({
      ...values,
      frequencies: values.frequencies.filter((row) => !isEmptyFrequency(row)),
    }),
    send: mutateAsync,
    readLatest: ({ loadedEntries }) => {
      const latest = findLatest();
      return latest && toNetTemplateValues(latest, loadedEntries);
    },
  });

  async function save(values: NetTemplateValues) {
    try {
      if (await versionedForm.save(values)) await onSaved(values);
    } catch (error) {
      // The page itself says that someone deleted it.
      const isJustDeleted = !!netTemplate && !isGone && !!readAll() && !findLatest();
      if (!isJustDeleted || !readProblem(error)) throw error;
    }
  }

  return { ...versionedForm, save, choices };
}
