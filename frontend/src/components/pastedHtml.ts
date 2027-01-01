import type { TagParseRule } from '@tiptap/pm/model';

const STYLE_COPY = 'data-pasted-style';
const STYLE_ELEMENT = /<style\b[\s\S]*?(?:<\/style\s*>|$)/gi;
const START_TAG = /<[a-z](?:"[^"]*"|'[^']*'|[^'">])*>/gi;
const STYLE_ATTRIBUTE = /\sstyle\s*=/gi;

/**
 * Renames the styles in HTML from the clipboard before the editor reads it. NCM's security rules
 * would block them, and the browser would report each one. The editor decides what stays; this is
 * no protection.
 */
export const withRenamedStyles = (html: string) =>
  html
    .replace(STYLE_ELEMENT, '')
    .replace(START_TAG, (tag) => tag.replace(STYLE_ATTRIBUTE, ` ${STYLE_COPY}=`));

const hasPastedStyle = (element: HTMLElement, style: RegExp) =>
  style.test(element.getAttribute(STYLE_COPY) ?? '');

/** Finds formatting that Google Docs and others write as a style. Headings have a look of their own. */
export const pastedStyleRule = (style: RegExp): TagParseRule => ({
  tag: `[${STYLE_COPY}]:not(h1, h2, h3, h4, h5, h6)`,
  // The same element can have more than one kind of formatting.
  consuming: false,
  getAttrs: (element) => hasPastedStyle(element, style) && null,
});

/** For an element whose style takes its usual meaning away, such as `<b>` around a whole text. */
export const unlessPastedStyle = (tag: string, style: RegExp): TagParseRule => ({
  tag,
  getAttrs: (element) => !hasPastedStyle(element, style) && null,
});
