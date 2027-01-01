import { z } from 'zod';

/** The limit of the backend, for the HTML (spec A3.5 AC4). */
export const MAX_RICH_TEXT_CHARACTERS = 20_000;

/** Every `<` and `>` of the text itself is written as `&lt;` and `&gt;`, so these are only tags. */
const TAG = /<(\/?[a-z]+\d?)[^>]*>/g;
const SPACE = /&nbsp;|\s|\p{Cf}/gu;

/** The HTML of an editor as NCM stores it: without the classes that give it its look. */
export const withoutAttributes = (html: string) => html.replace(TAG, '<$1>');

const hasText = (html: string) => html.replace(TAG, '').replace(SPACE, '') !== '';

/** For `RichTextField`. */
export const richTextRule = (missingMessage: string) =>
  z
    .string()
    .refine(hasText, missingMessage)
    .max(MAX_RICH_TEXT_CHARACTERS, 'The text is too long. Shorten it before you save.');
