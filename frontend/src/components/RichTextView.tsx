import { EditorContent, useEditor } from '@tiptap/react';
import { RICH_TEXT_OPTIONS } from './richTextExtensions';
import styles from './RichTextContent.module.css';

export interface RichTextViewProps {
  html: string;
  /** What the text is, for screen readers. */
  label: string;
}

/** `RichText` once the code of the editor is loaded. */
export function RichTextView({ html, label }: RichTextViewProps) {
  const editor = useEditor(
    {
      ...RICH_TEXT_OPTIONS,
      content: html,
      editable: false,
      editorProps: {
        attributes: { class: styles.content ?? '', role: 'group', 'aria-label': label },
      },
    },
    [html, label],
  );

  return <EditorContent editor={editor} />;
}
