import { z } from 'zod';

const MIN_PASSWORD_CHARACTERS = 12;

export const emailRule = z.email('Enter your email address.');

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
