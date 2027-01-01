import { createColumnHelper } from '@tanstack/react-table';
import type { NetTemplateResponse, RollCallResponse } from '../../api';
import { ButtonLink } from '../../components/ButtonLink';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';
import { frequencyName } from './frequencyTexts';
import { netTemplatePath } from './groupSections';

/** A Net Template as a row of the table. What is empty is undefined, so it stands last. */
export interface ListedNetTemplate {
  id: string;
  path: string;
  name: string;
  netType: string;
  bands?: string;
  primaryFrequency?: string;
  rollCall?: string;
}

export function toListedNetTemplate(
  groupId: string,
  { id, name, netType, bands, frequencies, rollCallId }: NetTemplateResponse,
  rollCalls: RollCallResponse[],
): ListedNetTemplate {
  const primary = frequencies[0];
  return {
    id,
    path: netTemplatePath(groupId, id),
    name,
    netType: netType.name,
    bands: bands.map((band) => band.name).join(', ') || undefined,
    primaryFrequency:
      primary && frequencyName({ frequency: primary.frequency, bandName: primary.band.name }),
    rollCall: rollCalls.find((rollCall) => rollCall.id === rollCallId)?.name,
  };
}

const column = createColumnHelper<typeof TABLE_FEATURES, ListedNetTemplate>();

export const NET_TEMPLATE_COLUMNS = column.columns([
  column.accessor('name', {
    header: 'Net Template',
    cell: ({ row: { original } }) => (
      <ButtonLink variant="link" to={original.path}>
        {original.name}
      </ButtonLink>
    ),
  }),
  column.accessor('netType', { header: 'Net Type' }),
  column.accessor('bands', { header: 'Net Bands', cell: (cell) => cell.getValue() ?? 'None' }),
  column.accessor('primaryFrequency', {
    header: 'Primary Frequency',
    cell: (cell) => cell.getValue() ?? 'None',
  }),
  column.accessor('rollCall', { header: 'Roll Call', cell: (cell) => cell.getValue() ?? 'None' }),
]);
