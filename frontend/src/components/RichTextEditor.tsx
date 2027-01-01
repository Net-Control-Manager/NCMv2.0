import { EditorContent, useEditor } from '@tiptap/react';
import { type Ref, useCallback, useEffect, useImperativeHandle } from 'react';
import { useFocusByLabel } from '../hooks/useFocusByLabel';
import { withoutAttributes } from '../lib/richText';
import type { FieldInputProps } from './Field';
import { withRenamedStyles } from './pastedHtml';
import { refusePaste } from './refusedPaste';
import contentStyles from './RichTextContent.module.css';
import styles from './RichTextEditor.module.css';
import { RICH_TEXT_OPTIONS } from './richTextExtensions';
import { RichTextToolbar } from './RichTextToolbar';

export interface RichTextEditorProps {
  /** As it is when the editor opens. Later values are ignored. */
  initialHtml: string;
  onChange: (html: string) => void;
  onBlur: () => void;
  onPasteTooLong: () => void;
  labelId: string;
  inputProps: FieldInputProps;
  ref: Ref<{ focus: () => void }>;
}

/** The editor of a `RichTextField`, once its code is loaded. */
export function RichTextEditor({
  initialHtml,
  onChange,
  onBlur,
  onPasteTooLong,
  labelId,
  inputProps: { id, readOnly, ...inputProps },
  ref,
}: RichTextEditorProps) {
  const editor = useEditor({
    ...RICH_TEXT_OPTIONS,
    content: initialHtml,
    // "- " and "1. " start a list. Signs such as * and # in the middle of a text stay as they are.
    enableInputRules: ['bulletList', 'orderedList'],
    enablePasteRules: false,
    editorProps: {
      handleDOMEvents: {
        paste: (_view, event) => refusePaste(event, event.clipboardData, onPasteTooLong),
        drop: (_view, event) => refusePaste(event, event.dataTransfer, onPasteTooLong),
      },
      transformPastedHTML: withRenamedStyles,
      attributes: {
        id,
        class: [contentStyles.content, styles.text].join(' '),
        // Also while it is read-only, or it would lose the focus then.
        tabindex: '0',
        'aria-multiline': 'true',
        'aria-labelledby': labelId,
        'aria-readonly': readOnly.toString(),
        'aria-invalid': inputProps['aria-invalid'].toString(),
        'aria-describedby': inputProps['aria-describedby'] ?? '',
      },
    },
    onUpdate: ({ editor: changed }) => {
      onChange(changed.isEmpty ? '' : withoutAttributes(changed.getHTML()));
    },
    onBlur,
  });

  useEffect(() => {
    editor.setEditable(!readOnly, false);
  }, [editor, readOnly]);
  const focus = useCallback(() => {
    editor.commands.focus();
  }, [editor]);
  useImperativeHandle(ref, () => ({ focus }), [focus]);
  useFocusByLabel(labelId, focus);

  return (
    <div
      className={[styles.editor, inputProps['aria-invalid'] && styles.invalid]
        .filter(Boolean)
        .join(' ')}
    >
      <RichTextToolbar editor={editor} textId={id} isReadOnly={readOnly} />
      <EditorContent editor={editor} className={styles.scroll} />
    </div>
  );
}
