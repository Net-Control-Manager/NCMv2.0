import { z } from 'zod';
import type {
  ChangeGroupInformationRequest,
  ChosenOrTypedRequest,
  CreateGroupRequest,
  GroupFrequencyRequest,
  InviteManagerRequest,
} from '../api';
import { isSameName } from './names';

/** The limits of the backend (spec A3.2 §5, §6). */
export const MAX_FREQUENCIES = 50;
export const MAX_NEW_MANAGERS = 20;
const MAX_LOGO_MEGABYTES = 5;
const LOGO_TYPES = ['image/jpeg', 'image/png'];

export const textRule = (maxCharacters: number) =>
  z
    .string()
    .trim()
    .max(maxCharacters, `Use at most ${maxCharacters.toLocaleString('en-US')} characters.`);

export const requiredTextRule = (maxCharacters: number, missingMessage: string) =>
  textRule(maxCharacters).min(1, missingMessage);

const logoRule = z
  .instanceof(File, { error: 'Choose a picture.' })
  .refine(
    ({ size }) => size <= MAX_LOGO_MEGABYTES * 1024 * 1024,
    `The logo can have at most ${MAX_LOGO_MEGABYTES.toString()} MB. Choose a smaller picture.`,
  )
  // Some computers don't know the type of a file. NCM itself looks at its content (spec A3.2 AC7).
  .refine(({ type }) => !type || LOGO_TYPES.includes(type), 'Choose a JPG or PNG picture.');

export const logoSchema = z.object({ logo: logoRule });

/** A row that someone added and left empty counts as no row. */
const isFilledIn = (row: Record<string, string>) => Object.values(row).some((text) => text.trim());

export const BAND_MISSING = 'Choose a Band.';
export const FREQUENCY_MISSING = 'Enter a frequency.';

const frequencyRowSchema = z
  .object({ bandId: z.string(), frequency: textRule(50), backupFrequency: textRule(50) })
  .superRefine((row, context) => {
    if (!isFilledIn(row)) return;
    if (!row.bandId) {
      context.addIssue({ code: 'custom', path: ['bandId'], message: BAND_MISSING });
    }
    if (!row.frequency) {
      context.addIssue({ code: 'custom', path: ['frequency'], message: FREQUENCY_MISSING });
    }
  });

/** One frequency that is saved on its own. */
export const frequencySchema = z.object({
  bandId: z.string().min(1, BAND_MISSING),
  frequency: requiredTextRule(50, FREQUENCY_MISSING),
  backupFrequency: textRule(50),
});

export type FrequencyFieldValues = z.infer<typeof frequencySchema>;

export const EMPTY_FREQUENCY: FrequencyFieldValues = {
  bandId: '',
  frequency: '',
  backupFrequency: '',
};

const isEmailAddress = (contact: string) => contact.includes('@');

const contactRule = textRule(254).refine(
  (contact) => !isEmailAddress(contact) || z.email().safeParse(contact).success,
  'Enter a callsign or a complete email address.',
);

export const managerSchema = z.object({
  contact: contactRule.refine(Boolean, 'Enter a callsign or an email address.'),
});

const groupInformationFields = {
  name: requiredTextRule(100, 'Enter the name of the Group.'),
  groupType: requiredTextRule(50, 'Choose or type what kind of Group it is.'),
  callsign: requiredTextRule(20, 'Enter the callsign of the Group.'),
  website: textRule(500).regex(
    /^(https?:\/\/[^\s/?#]\S*)?$/i,
    'Enter the whole address, such as https://example.org.',
  ),
  description: textRule(2000),
};

/** A Group Type, Net Type or Band. */
export const namedEntrySchema = z.object({ id: z.string(), name: z.string() });

export type NamedEntry = z.infer<typeof namedEntrySchema>;

/** The version and the loaded Group Type are the ones that the typed information is based on. */
export const groupInformationSchema = z.object({
  ...groupInformationFields,
  loadedGroupType: namedEntrySchema,
  version: z.number(),
});

export type GroupInformation = z.infer<typeof groupInformationSchema>;

/** What an Admin can change of it (spec A3.7 AC2). */
export const groupNamesSchema = groupInformationSchema
  .pick({ name: true, callsign: true, version: true })
  .extend({ groupTypeId: z.string() });

export type GroupNames = z.infer<typeof groupNamesSchema>;

export const newGroupSchema = z.object({
  ...groupInformationFields,
  logo: logoRule.optional(),
  managers: z.array(z.object({ contact: contactRule })),
  frequencies: z.array(frequencyRowSchema),
});

export type NewGroup = z.infer<typeof newGroupSchema>;

export const EMPTY_GROUP: NewGroup = {
  name: '',
  groupType: '',
  callsign: '',
  website: '',
  description: '',
  logo: undefined,
  managers: [],
  frequencies: [],
};

export function toFrequencyRequest({
  backupFrequency,
  ...row
}: FrequencyFieldValues): GroupFrequencyRequest {
  return { ...row, backupFrequency: backupFrequency || undefined };
}

/**
 * For an entry that someone chooses or types by its name. Without an ID, NCM saves the name as their
 * own entry, unless they can choose one with this name. Of several with the same name, the first
 * one counts.
 */
export function toChosenOrTyped(known: NamedEntry[], name: string): ChosenOrTypedRequest {
  const chosen = known.find((entry) => isSameName(entry.name, name));
  return chosen ? { id: chosen.id } : { name };
}

/** An untouched Group Type stays the same one, also if it has a new name now (spec A3.7 AC5). */
export function toInformationRequest(
  { groupType, loadedGroupType, ...information }: GroupInformation,
  groupTypes: NamedEntry[],
): ChangeGroupInformationRequest {
  return {
    ...information,
    groupType: toChosenOrTyped([loadedGroupType, ...groupTypes], groupType),
  };
}

/** What creates the Group. Its logo and managers are sent after it exists. */
export function toCreateGroupRequest(group: NewGroup): CreateGroupRequest {
  return {
    name: group.name,
    groupType: group.groupType,
    callsign: group.callsign,
    website: group.website || undefined,
    description: group.description || undefined,
    frequencies: group.frequencies.filter(isFilledIn).map(toFrequencyRequest),
  };
}

/** The callsigns and email addresses to add, each once. */
export function toContacts({ managers }: NewGroup) {
  const contacts = managers.map(({ contact }) => [contact.toUpperCase(), contact] as const);
  return [...new Map(contacts).values()].filter(Boolean);
}

export function toInvitation(contact: string): InviteManagerRequest {
  return isEmailAddress(contact) ? { email: contact } : { callsign: contact };
}
