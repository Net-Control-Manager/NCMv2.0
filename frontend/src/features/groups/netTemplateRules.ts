import { z } from 'zod';
import type { NetTemplateRequest, NetTemplateResponse } from '../../api';
import {
  BAND_MISSING,
  FREQUENCY_MISSING,
  type NamedEntry,
  namedEntrySchema,
  requiredTextRule,
  textRule,
  toChosenOrTyped,
} from '../../lib/groupRules';
import { findSame, isSameName } from '../../lib/names';

/** The limits of the backend (spec A3.4 §6). */
const MAX_BANDS = 50;
const MAX_NAME = 50;

/** What a default net name can have in it (spec A3.4 §5). Filled in when a net is created. */
export const NET_NAME_VARIABLES = [
  { variable: '{group}', meaning: 'Group name' },
  { variable: '{groupcall}', meaning: 'Group callsign' },
  { variable: '{type}', meaning: 'Net Type' },
  { variable: '{date}', meaning: 'Net date' },
  { variable: '{freq}', meaning: 'Primary frequency' },
] as const;

const VARIABLE = /\{(?:group|groupcall|type|date|freq)\}/g;
const hasOnlyVariables = (netName: string) => !/[{}]/.test(netName.replace(VARIABLE, ''));

const frequencyRowSchema = z
  .object({ band: z.string(), frequency: textRule(50), backupFrequency: textRule(50) })
  .superRefine((row, context) => {
    if (isEmptyFrequency(row)) return;
    if (!row.band) {
      context.addIssue({ code: 'custom', path: ['band'], message: BAND_MISSING });
    }
    if (!row.frequency) {
      context.addIssue({ code: 'custom', path: ['frequency'], message: FREQUENCY_MISSING });
    }
  });

export type FrequencyRow = z.infer<typeof frequencyRowSchema>;

/** Nothing is typed in it. A Band alone doesn't count, because choosing one adds its row. */
export const isEmptyFrequency = ({ frequency, backupFrequency }: FrequencyRow) =>
  !frequency.trim() && !backupFrequency.trim();

/**
 * The Net Type and the Bands that were loaded, with the names that the form got. An Admin may give
 * them new ones meanwhile (spec A3.7 AC5).
 */
const loadedEntriesSchema = z.object({
  netTypes: z.array(namedEntrySchema),
  bands: z.array(namedEntrySchema),
});

type LoadedEntries = z.infer<typeof loadedEntriesSchema>;

const NOTHING_LOADED: LoadedEntries = { netTypes: [], bands: [] };

/** Bands and the Net Type are names here. Their IDs are looked up when the form is sent. */
export const netTemplateSchema = z.object({
  name: requiredTextRule(100, 'Enter the name of the Net Template.'),
  defaultNetName: requiredTextRule(200, 'Enter a default net name.').refine(
    hasOnlyVariables,
    'Use { and } only for {group}, {groupcall}, {type}, {date} and {freq}.',
  ),
  netType: requiredTextRule(MAX_NAME, 'Choose or type a Net Type.'),
  bands: z.array(z.string()),
  /** The field for the next one. Whoever saves with a text in it most likely forgot to add it. */
  newBand: z
    .string()
    .refine((typed) => !typed.trim(), 'Press “Add” to choose this Band, or empty the field.'),
  frequencies: z.array(frequencyRowSchema),
  /** Empty for none. */
  rollCallId: z.string(),
  loadedEntries: loadedEntriesSchema,
  /** The one that the typed values are based on. */
  version: z.number(),
});

export type NetTemplateValues = z.infer<typeof netTemplateSchema>;

const EMPTY_NET_TEMPLATE: NetTemplateValues = {
  name: '',
  defaultNetName: '',
  netType: '',
  bands: [],
  newBand: '',
  frequencies: [],
  rollCallId: '',
  loadedEntries: NOTHING_LOADED,
  version: 0,
};

/** Why a Band, as it would be added, can't be chosen, or undefined if it can. */
export function whyNotChosen(band: string, chosen: string[]) {
  if (!band) return 'Choose or type a Band.';
  if (band.length > MAX_NAME) return `Use at most ${MAX_NAME.toString()} characters.`;
  const same = findSame(chosen, band);
  if (same) return `${same} is already chosen.`;
  if (chosen.length >= MAX_BANDS) {
    return `A Net Template can have at most ${MAX_BANDS.toString()} Net Bands.`;
  }
}

/** @param earlier what the form was based on before, if something typed stays in it */
export function toNetTemplateValues(
  netTemplate?: NetTemplateResponse,
  earlier = NOTHING_LOADED,
): NetTemplateValues {
  if (!netTemplate) return EMPTY_NET_TEMPLATE;
  const { name, defaultNetName, netType, bands, frequencies, rollCallId, version } = netTemplate;
  return {
    name,
    defaultNetName,
    netType: netType.name,
    bands: bands.map((band) => band.name),
    newBand: '',
    frequencies: frequencies.map(({ band, frequency, backupFrequency }) => ({
      band: band.name,
      frequency,
      backupFrequency: backupFrequency ?? '',
    })),
    rollCallId: rollCallId ?? '',
    loadedEntries: {
      netTypes: [netType, ...earlier.netTypes],
      bands: [...bands, ...frequencies.map(({ band }) => band), ...earlier.bands],
    },
    version,
  };
}

/** What the User can choose now. If several have the same name, the first one counts. */
export interface NetChoices {
  netTypes: NamedEntry[];
  bands: NamedEntry[];
  rollCalls: { id: string }[];
}

/** Each name once. */
export const namesOf = (entries: NamedEntry[]) =>
  entries
    .map(({ name }) => name)
    .filter((name, index, names) => names.findIndex((other) => isSameName(other, name)) === index);

/** What was loaded comes first, so it stays the same entry, also if it has a new name now. */
const withLoaded = (choosable: NamedEntry[], loaded: NamedEntry[]) => [
  ...loaded.filter(({ id }) => choosable.some((entry) => entry.id === id)),
  ...choosable,
];

/** Empty rows for frequencies and a Roll Call that is gone are left out. */
export function toNetTemplateRequest(
  values: NetTemplateValues,
  choices: NetChoices,
): NetTemplateRequest {
  const netTypes = withLoaded(choices.netTypes, values.loadedEntries.netTypes);
  const bands = withLoaded(choices.bands, values.loadedEntries.bands);
  return {
    name: values.name,
    defaultNetName: values.defaultNetName,
    netType: toChosenOrTyped(netTypes, values.netType),
    bands: values.bands.map((band) => toChosenOrTyped(bands, band)),
    frequencies: values.frequencies
      .filter((row) => !isEmptyFrequency(row))
      .map(({ band, frequency, backupFrequency }) => ({
        band: toChosenOrTyped(bands, band),
        frequency,
        backupFrequency: backupFrequency || undefined,
      })),
    rollCallId: choices.rollCalls.find(({ id }) => id === values.rollCallId)?.id,
  };
}
