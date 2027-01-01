import { z } from 'zod';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { Form } from './Form';
import { TextField } from './TextField';

const schema = z.object({ text: z.string().trim().max(254, 'Enter at most 254 characters.') });

interface TableSearchProps {
  /** What can be searched, for example "Email address or name". */
  label: string;
  onSearch: (text: string) => void;
}

/** Searches a list when Enter or the button is pressed. An empty text shows everything again. */
export function TableSearch({ label, onSearch }: TableSearchProps) {
  const form = useSchemaForm(schema, { text: '' });

  return (
    <Form
      form={form}
      isInline
      submitLabel="Search"
      onSubmit={({ text }) => {
        onSearch(text);
        return Promise.resolve();
      }}
    >
      {/* The browser must not keep what was searched: it can be an email address. */}
      <TextField
        name="text"
        label={label}
        isLabelHidden
        placeholder={label}
        type="search"
        autoComplete="off"
        spellCheck={false}
      />
    </Form>
  );
}
