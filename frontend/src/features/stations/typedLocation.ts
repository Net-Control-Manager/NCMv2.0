import { z } from 'zod';

const MAX_LENGTH = 500;
const textRule = z.string().trim();

/** Either one text, or two streets that cross. */
export const typedLocationSchema = z
  .object({
    isCrossing: z.boolean(),
    location: textRule,
    street: textRule,
    crossingStreet: textRule,
    city: textRule,
  })
  .superRefine((typed, context) => {
    const required = typed.isCrossing
      ? (['street', 'crossingStreet', 'city'] as const)
      : (['location'] as const);
    for (const field of required) {
      if (!typed[field]) {
        context.addIssue({ code: 'custom', path: [field], message: 'Enter this first.' });
      }
    }
    if (locationText(typed).length > MAX_LENGTH) {
      context.addIssue({
        code: 'custom',
        path: [required[0]],
        message: `Enter at most ${String(MAX_LENGTH)} characters.`,
      });
    }
  });

export type TypedLocation = z.infer<typeof typedLocationSchema>;

export const NO_LOCATION: TypedLocation = {
  isCrossing: false,
  location: '',
  street: '',
  crossingStreet: '',
  city: '',
};

/** What the API expects: a crossing is a JSON object, everything else is plain text. */
export function locationText({
  isCrossing,
  location,
  street,
  crossingStreet,
  city,
}: TypedLocation) {
  return isCrossing ? JSON.stringify({ streets: [street, crossingStreet], city }) : location;
}
