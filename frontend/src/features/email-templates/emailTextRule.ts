import { z } from 'zod';

/** The API checks the rest, and explains what is wrong. */
export const emailTextRule = z.string().regex(/\S/, 'Enter a text.');
