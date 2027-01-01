import { useRichTextParts } from '../hooks/useRichTextParts';
import { RichTextPartsMissing } from './RichTextPartsMissing';
import type { RichTextViewProps } from './RichTextView';

/**
 * A formatted text that NCM stored. Never show one in another way: the editor in read-only mode
 * leaves out everything but the allowed formatting, whatever is stored (spec A3.5 AC5).
 */
export function RichText(props: RichTextViewProps) {
  const { data: parts, isError } = useRichTextParts();

  if (!parts) return <RichTextPartsMissing hasFailed={isError} />;
  return <parts.RichTextView {...props} />;
}
