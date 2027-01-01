import { useState } from 'react';
import { useController } from 'react-hook-form';
import { useRichTextParts } from '../hooks/useRichTextParts';
import { MAX_RICH_TEXT_CHARACTERS } from '../lib/richText';
import { Field, labelIdOf } from './Field';
import styles from './RichTextField.module.css';
import { RichTextPartsMissing } from './RichTextPartsMissing';
import { StatusMessage } from './StatusMessage';

interface RichTextFieldProps {
  /** The field's name in the schema of the surrounding `Form`, which should use `richTextRule`. */
  name: string;
  label: string;
}

const inWords = (count: number) => count.toLocaleString('en-US');

/**
 * For text with bold, italic, underlined words, headings and lists. Its value is the HTML that NCM
 * stores, or an empty text. It reads the value only when it opens, so after a `form.reset` it needs
 * a new `key`.
 */
export function RichTextField({ name, label }: RichTextFieldProps) {
  const { field } = useController<Record<string, string>>({ name });
  const { data: parts, isError } = useRichTextParts();
  const [wasPasteTooLong, setWasPasteTooLong] = useState(false);
  const length = field.value.length;
  const isTooLong = length > MAX_RICH_TEXT_CHARACTERS;

  return (
    <div className={styles.part}>
      <Field name={name} label={label}>
        {(inputProps) =>
          parts ? (
            <parts.RichTextEditor
              ref={field.ref}
              initialHtml={field.value}
              labelId={labelIdOf(inputProps.id)}
              inputProps={inputProps}
              onChange={(html) => {
                setWasPasteTooLong(false);
                field.onChange(html);
              }}
              onBlur={field.onBlur}
              onPasteTooLong={() => {
                setWasPasteTooLong(true);
              }}
            />
          ) : (
            <RichTextPartsMissing hasFailed={isError} />
          )
        }
      </Field>
      <p className={isTooLong ? styles.tooLong : styles.count}>
        {inWords(length)} of {inWords(MAX_RICH_TEXT_CHARACTERS)} characters, with formatting
      </p>
      {/* Not the count itself, or a screen reader would read it out after each letter. */}
      <StatusMessage>
        {wasPasteTooLong
          ? 'That is too much to paste at once. Paste a smaller part, or paste it without formatting.'
          : isTooLong && 'The text is too long now.'}
      </StatusMessage>
    </div>
  );
}
