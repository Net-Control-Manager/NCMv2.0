import { type ChainedCommands, type Editor, useEditorState } from '@tiptap/react';
import type { ReactNode } from 'react';
import { HiddenText } from './HiddenText';
import { Icon } from './Icon';
import { HEADING_LEVEL, SUBHEADING_LEVEL } from './richTextExtensions';
import styles from './RichTextToolbar.module.css';

interface Tool {
  name: string;
  content: ReactNode;
  isActive: (editor: Editor) => boolean;
  toggle: (commands: ChainedCommands) => ChainedCommands;
}

/** A picture, with its name for screen readers and as a tooltip. */
const iconContent = (icon: Parameters<typeof Icon>[0]['name'], name: string) => (
  <>
    <Icon name={icon} />
    <HiddenText>{name}</HiddenText>
  </>
);

const TOOLS: Tool[] = [
  {
    name: 'Bold',
    content: iconContent('bold', 'Bold'),
    isActive: (editor) => editor.isActive('bold'),
    toggle: (commands) => commands.toggleBold(),
  },
  {
    name: 'Italic',
    content: iconContent('italic', 'Italic'),
    isActive: (editor) => editor.isActive('italic'),
    toggle: (commands) => commands.toggleItalic(),
  },
  {
    name: 'Underline',
    content: iconContent('underline', 'Underline'),
    isActive: (editor) => editor.isActive('underline'),
    toggle: (commands) => commands.toggleUnderline(),
  },
  {
    name: 'Bulleted list',
    content: iconContent('bulletedList', 'Bulleted list'),
    isActive: (editor) => editor.isActive('bulletList'),
    toggle: (commands) => commands.toggleBulletList(),
  },
  {
    name: 'Numbered list',
    content: iconContent('numberedList', 'Numbered list'),
    isActive: (editor) => editor.isActive('orderedList'),
    toggle: (commands) => commands.toggleOrderedList(),
  },
  {
    name: 'Heading',
    content: 'Heading',
    isActive: (editor) => editor.isActive('heading', { level: HEADING_LEVEL }),
    toggle: (commands) => commands.toggleHeading({ level: HEADING_LEVEL }),
  },
  {
    name: 'Subheading',
    content: 'Subheading',
    isActive: (editor) => editor.isActive('heading', { level: SUBHEADING_LEVEL }),
    toggle: (commands) => commands.toggleHeading({ level: SUBHEADING_LEVEL }),
  },
];

interface RichTextToolbarProps {
  editor: Editor;
  /** The ID of the text that the buttons change. */
  textId: string;
  isReadOnly: boolean;
}

/** The buttons for the formatting of a text. Each shows whether it is on where the cursor is. */
export function RichTextToolbar({ editor, textId, isReadOnly }: RichTextToolbarProps) {
  const active = useEditorState({
    editor,
    selector: ({ editor: current }) => TOOLS.map(({ isActive }) => isActive(current)),
  });

  return (
    <div role="group" aria-label="Formatting" className={styles.toolbar}>
      {TOOLS.map(({ name, content, toggle }, index) => (
        <button
          key={name}
          type="button"
          title={name}
          aria-pressed={active[index]}
          aria-controls={textId}
          aria-disabled={isReadOnly || undefined}
          className={styles.tool}
          onClick={() => {
            if (!isReadOnly) toggle(editor.chain().focus()).run();
          }}
        >
          {content}
        </button>
      ))}
    </div>
  );
}
