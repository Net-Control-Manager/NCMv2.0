import { z } from 'zod';
import { requiredTextRule } from '../../lib/groupRules';
import { richTextRule } from '../../lib/richText';

/** A Preamble or a Closing. */
export const groupTextSchema = z.object({
  name: requiredTextRule(100, 'Enter a name.'),
  text: richTextRule('Enter the text.'),
});

export type GroupTextValues = z.infer<typeof groupTextSchema>;
