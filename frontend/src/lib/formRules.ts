import { z } from 'zod';

const MIN_PASSWORD_CHARACTERS = 12;

export const emailRule = z.email('Enter your email address.');

/** For the password of an existing account. */
export const passwordRule = z.string().min(1, 'Enter your password.');

/**
 * Looks like a phone number, with room for an extension, or empty. Only the backend knows whether
 * the number is valid; its answer is shown at the field.
 */
export const phoneNumberRule = z
  .string()
  .trim()
  .regex(
    /^([+(\d].{4,59})?$/,
    'Enter a phone number, such as +1 402 555 0100, or leave this empty.',
  );

/** Only the backend knows which callsigns exist or are allowed. */
export const callsignRule = z.string().trim().min(1, 'Enter a callsign.').max(100);

export const codeRule = z.string().trim().min(1, 'Enter the code.');

/** For `NewPasswordFields`. The backend also refuses passwords that are too long or were leaked. */
export const newPasswordSchema = z
  .object({
    newPassword: z
      .string()
      .refine(
        (password) => Array.from(password).length >= MIN_PASSWORD_CHARACTERS,
        'Use at least 12 characters.',
      ),
    repeatedPassword: z.string(),
  })
  .refine(({ newPassword, repeatedPassword }) => newPassword === repeatedPassword, {
    path: ['repeatedPassword'],
    error: 'The two passwords are different.',
  });
