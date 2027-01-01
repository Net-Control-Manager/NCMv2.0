import type { TagParseRule } from '@tiptap/pm/model';

const STYLE_COPY = 'data-pasted-style';
/** The only two that the browser would report also in a document of `DOMParser`. */
const REPORTED_TAG = /<(\/?)(base|template)/gi;
const CELLS_WITHOUT_TABLE = /^(?:\s|<meta\s[^>]*>)*<t(?:[dhr]|body|head|foot)\b/i;

/** What holds no formatted text, and what a second reading could understand in another way. */
const LEFT_OUT =
  'link, meta, title, style, script, noscript, object, svg, math, iframe, noembed, noframes, plaintext, xmp';

/**
 * Renames the styles in HTML from the clipboard before the editor reads it. NCM's security rules
 * would block them, and the browser would report each one. The editor decides what stays; this is
 * no protection.
 *
 * Those rules don't apply to a document of `DOMParser`, and it loads nothing.
 */
export function withRenamedStyles(html: string): string {
  const harmless = html.replace(REPORTED_TAG, '<$1x-$2');
  const complete = CELLS_WITHOUT_TABLE.test(harmless) ? `<table>${harmless}` : harmless;
  const { body } = new DOMParser().parseFromString(complete, 'text/html');

  body.querySelectorAll(LEFT_OUT).forEach((element) => {
    element.remove();
  });
  body.querySelectorAll('[style]').forEach((element) => {
    element.setAttribute(STYLE_COPY, element.getAttribute('style') ?? '');
    element.removeAttribute('style');
  });
  return body.innerHTML;
}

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
