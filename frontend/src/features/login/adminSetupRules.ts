import { z } from 'zod';
import { codeRule } from '../../lib/formRules';

/** For `AdminSetupFields`. */
export const adminSetupRules = {
  firstName: z.string().trim().min(1, 'Enter your first name.'),
  lastName: z.string().trim().min(1, 'Enter your last name.'),
  code: codeRule,
};
