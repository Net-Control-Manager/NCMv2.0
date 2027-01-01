import { createColumnHelper } from '@tanstack/react-table';
import type { ReactNode } from 'react';
import type { NetTemplateResponse, RollCallResponse } from '../../api';
import { Button } from '../../components/Button';
import { ButtonLink } from '../../components/ButtonLink';
import type { TABLE_FEATURES } from '../../lib/tableFeatures';
import { frequencyName } from './frequencyTexts';
import { netTemplatePath } from './groupSections';

/** A Net Template as a row of the table. What is empty is undefined, so it stands last. */
export interface ListedNetTemplate extends Pick<
  NetTemplateResponse,
  'defaultNetName' | 'frequencies'
> {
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
  { id, name, defaultNetName, netType, bands, frequencies, rollCallId }: NetTemplateResponse,
  rollCalls: RollCallResponse[],
): ListedNetTemplate {
  const primary = frequencies[0];
  return {
    id,
    path: netTemplatePath(groupId, id),
    name,
    defaultNetName,
    frequencies,
    netType: netType.name,
    bands: bands.map((band) => band.name).join(', ') || undefined,
    primaryFrequency:
      primary && frequencyName({ frequency: primary.frequency, bandName: primary.band.name }),
    rollCall: rollCalls.find((rollCall) => rollCall.id === rollCallId)?.name,
  };
}

const column = createColumnHelper<typeof TABLE_FEATURES, ListedNetTemplate>();

const columnsWith = (nameCell: (row: ListedNetTemplate) => ReactNode) =>
  column.columns([
    column.accessor('name', {
      header: 'Net Template',
      cell: ({ row: { original } }) => nameCell(original),
    }),
    column.accessor('netType', { header: 'Net Type' }),
    column.accessor('bands', { header: 'Net Bands', cell: (cell) => cell.getValue() ?? 'None' }),
    column.accessor('primaryFrequency', {
      header: 'Primary Frequency',
      cell: (cell) => cell.getValue() ?? 'None',
    }),
    column.accessor('rollCall', { header: 'Roll Call', cell: (cell) => cell.getValue() ?? 'None' }),
  ]);

/** The name opens the editor. */
export const NET_TEMPLATE_COLUMNS = columnsWith(({ name, path }) => (
  <ButtonLink variant="link" to={path}>
    {name}
  </ButtonLink>
));

/** For those who can only look. Keep the result: new columns would lose the focus. */
export const openedNetTemplateColumns = (onOpen: (netTemplate: ListedNetTemplate) => void) =>
  columnsWith((netTemplate) => (
    <Button
      variant="link"
      onClick={() => {
        onOpen(netTemplate);
      }}
    >
      {netTemplate.name}
    </Button>
  ));
