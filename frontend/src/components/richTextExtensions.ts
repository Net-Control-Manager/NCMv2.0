import { wrappingInputRule } from '@tiptap/core';
import { Bold } from '@tiptap/extension-bold';
import { Document } from '@tiptap/extension-document';
import { HardBreak } from '@tiptap/extension-hard-break';
import { Heading } from '@tiptap/extension-heading';
import { Italic } from '@tiptap/extension-italic';
import { BulletList, ListItem, ListKeymap, OrderedList } from '@tiptap/extension-list';
import { Paragraph } from '@tiptap/extension-paragraph';
import { Text } from '@tiptap/extension-text';
import { Underline } from '@tiptap/extension-underline';
import { UndoRedo } from '@tiptap/extensions';
import { pastedStyleRule, unlessPastedStyle } from './pastedHtml';
import styles from './RichTextContent.module.css';

/** Below the title of a page (1) and of its dialogs and sections (2). */
export const HEADING_LEVEL = 3;
export const SUBHEADING_LEVEL = 4;

const BoldAlsoPasted = Bold.extend({
  parseHTML: () => [
    { tag: 'strong' },
    unlessPastedStyle('b', /(^|;)\s*font-weight\s*:\s*(normal|400)/i),
    pastedStyleRule(/(^|;)\s*font-weight\s*:\s*(bold|[6-9]00)/i),
  ],
});

const ItalicAlsoPasted = Italic.extend({
  parseHTML: () => [
    { tag: 'em' },
    { tag: 'i' },
    pastedStyleRule(/(^|;)\s*font-style\s*:\s*italic/i),
  ],
});

const UnderlineAlsoPasted = Underline.extend({
  parseHTML: () => [
    { tag: 'u' },
    pastedStyleRule(/(^|;)\s*text-decoration(-line)?\s*:[^;]*underline/i),
  ],
});

/** The cells of a pasted table become lines. Otherwise their texts would stick together. */
const ParagraphOrCell = Paragraph.extend({
  parseHTML: () => [{ tag: 'p' }, { tag: 'td:not(:has(p))' }, { tag: 'th:not(:has(p))' }],
});

/** Headings of other levels, which come only from pasted text, become one of our two. */
const TwoHeadings = Heading.extend({
  parseHTML: () =>
    ([1, 2, 3, 4, 5, 6] as const).map((level) => ({
      tag: `h${level.toString()}`,
      attrs: { level: Math.min(Math.max(level, HEADING_LEVEL), SUBHEADING_LEVEL) },
    })),
  renderHTML: ({ node }) =>
    node.attrs.level === HEADING_LEVEL
      ? ['h3', { class: styles.heading }, 0]
      : ['h4', { class: styles.subheading }, 0],
});

/** Always counts from 1: NCM stores no attributes, so another start would be lost. */
const ListFromOne = OrderedList.extend({
  renderHTML() {
    return ['ol', this.options.HTMLAttributes, 0];
  },
  addInputRules() {
    return [wrappingInputRule({ find: /^1\.\s$/, type: this.type })];
  },
});

/** Without Tab, which must lead out of the field. */
const ItemWithoutTab = ListItem.extend({
  addKeyboardShortcuts() {
    return { Enter: () => this.editor.commands.splitListItem(this.name) };
  },
});

/**
 * The classes give the text its look. They are never stored: see `withoutAttributes`.
 *
 * Exactly the formatting that NCM stores (spec A3.5 AC3, AC4). `RichTexts` in the backend must
 * allow the same. Everything else in a pasted text is left out.
 */
const RICH_TEXT_EXTENSIONS = [
  Document,
  Text,
  ParagraphOrCell.configure({ HTMLAttributes: { class: styles.block } }),
  HardBreak,
  BoldAlsoPasted,
  ItalicAlsoPasted,
  UnderlineAlsoPasted,
  TwoHeadings.configure({ levels: [HEADING_LEVEL, SUBHEADING_LEVEL] }),
  BulletList.configure({ HTMLAttributes: { class: styles.list } }),
  ListFromOne.configure({ HTMLAttributes: { class: styles.list } }),
  ItemWithoutTab,
  ListKeymap,
  UndoRedo,
];

/** For every use of Tiptap. It must not add its own `<style>`, which NCM's security rules block. */
export const RICH_TEXT_OPTIONS = {
  extensions: RICH_TEXT_EXTENSIONS,
  injectCSS: false,
  // Keeps two spaces in a row, as they were typed.
  parseOptions: { preserveWhitespace: true },
} as const;
