import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { useFieldArray } from 'react-hook-form';
import { expect, test, vi } from 'vitest';
import { z } from 'zod';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { CheckboxField } from './CheckboxField';
import { FieldRows } from './FieldRows';
import { Form } from './Form';
import { LogoField } from './LogoField';
import { SelectField } from './SelectField';
import { TextAreaField } from './TextAreaField';
import { TextField } from './TextField';

const schema = z.object({ email: z.email('Enter an email address.') });

function EmailForm({ onSubmit }: { onSubmit: () => Promise<unknown> }) {
  const form = useSchemaForm(schema, { email: '' });
  return (
    <Form form={form} onSubmit={onSubmit} submitLabel="Send">
      <TextField name="email" label="Email address" hint="We send you a link." />
    </Form>
  );
}

function submitEmail(email: string) {
  fireEvent.change(emailField(), { target: { value: email } });
  fireEvent.click(screen.getByRole('button', { name: 'Send' }));
}

function emailField() {
  return screen.getByLabelText('Email address');
}

test('submits values that follow the schema', async () => {
  const onSubmit = vi.fn(() => Promise.resolve());
  render(<EmailForm onSubmit={onSubmit} />);

  submitEmail('kd1abc@example.com');

  await waitFor(() => {
    expect(onSubmit).toHaveBeenCalledWith({ email: 'kd1abc@example.com' });
  });
  expect(screen.queryByRole('alert')).not.toBeInTheDocument();
});

test('AC22_aWrongValueIsExplainedAtItsFieldAndGetsTheFocus', async () => {
  const onSubmit = vi.fn(() => Promise.resolve());
  render(<EmailForm onSubmit={onSubmit} />);

  submitEmail('not an address');

  await waitFor(() => {
    expect(emailField()).toHaveAccessibleDescription('We send you a link. Enter an email address.');
  });
  expect(emailField()).toBeInvalid();
  expect(emailField()).toHaveFocus();
  expect(onSubmit).not.toHaveBeenCalled();
});

test('shows a field error from the API at its field', async () => {
  const problem = {
    code: 'BAD_REQUEST',
    detail: 'Invalid request content.',
    fieldErrors: [{ field: 'email', message: 'is not valid' }],
  };
  render(<EmailForm onSubmit={() => Promise.reject(problem as unknown as Error)} />);

  submitEmail('kd1abc@example.com');

  await waitFor(() => {
    expect(emailField()).toHaveAccessibleDescription('We send you a link. is not valid');
  });
});

test.each([
  [
    'the reason the API gives',
    { code: 'LOGIN_PAUSED', detail: 'Try again later.' },
    'Try again later.',
  ],
  [
    'an error at a field that the form does not have',
    { code: 'BAD_REQUEST', detail: 'Invalid.', fieldErrors: [{ field: 'token', message: 'x' }] },
    'Invalid.',
  ],
  [
    'an answer that is not from the API',
    '<html>429</html>',
    'NCM could not be reached. Try again in a moment.',
  ],
])('shows %s below the fields', async (_case, error, message) => {
  render(<EmailForm onSubmit={() => Promise.reject(error as unknown as Error)} />);

  submitEmail('kd1abc@example.com');

  expect(await screen.findByRole('alert')).toHaveTextContent(message);
});

const everythingSchema = z.object({
  text: z.string(),
  longText: z.string(),
  choice: z.string(),
  isChecked: z.boolean(),
  logo: z.instanceof(File),
  rows: z.array(z.object({ text: z.string() })),
});
const LOGO = new File(['made up'], 'logo.png', { type: 'image/png' });

function FormWithEveryField({ onSubmit }: { onSubmit: () => Promise<unknown> }) {
  const form = useSchemaForm(everythingSchema, {
    text: 'text',
    longText: 'long',
    choice: 'one',
    isChecked: false,
    logo: LOGO,
    rows: [{ text: 'row' }],
  });
  const rows = useFieldArray({ control: form.control, name: 'rows' });
  return (
    <Form form={form} onSubmit={onSubmit} submitLabel="Save">
      <TextField name="text" label="Text" />
      <TextAreaField name="longText" label="Long text" rows={2} />
      <SelectField name="choice" label="Choice" options={{ one: 'One', two: 'Two' }} />
      <CheckboxField name="isChecked" label="Checkbox" />
      <LogoField label="Logo" />
      <FieldRows
        name="rows"
        rows={rows}
        onAdd={() => {
          rows.append({ text: '' });
        }}
        title="Rows"
        hint="Any number"
        rowLabel="Row"
        addLabel="Add row"
        maxRows={3}
      >
        {(rowName) => <TextField name={`${rowName}.text`} label="Row text" />}
      </FieldRows>
    </Form>
  );
}

test('A33_AC2_AC3_nothingCanBeChangedWhileAFormIsSavedAndTheFocusStays', async () => {
  const saved = Promise.withResolvers<undefined>();
  const onSubmit = vi.fn(() => saved.promise);
  render(<FormWithEveryField onSubmit={onSubmit} />);
  const texts = ['Text', 'Long text', 'Row text'].map((label) => screen.getByLabelText(label));
  const checkbox = screen.getByLabelText('Checkbox');
  const logo = screen.getByLabelText('Logo');
  const buttons = ['Remove logo', 'Remove Row 1', 'Add row'].map((name) =>
    screen.getByRole('button', { name }),
  );
  texts[0]?.focus();

  fireEvent.submit(screen.getByLabelText('Text'));
  await waitFor(() => {
    expect(onSubmit).toHaveBeenCalledOnce();
  });

  texts.forEach((field) => {
    expect(field).toHaveAttribute('readonly');
  });
  expect(screen.getByRole('option', { name: 'Two' })).toBeDisabled();
  expect(screen.getByRole('option', { name: 'One' })).toBeEnabled();
  fireEvent.click(checkbox);
  expect(checkbox).not.toBeChecked();
  // `false`: the browser does nothing, so it opens no window to choose a file.
  expect(fireEvent.click(logo)).toBe(false);
  expect(fireEvent.drop(logo)).toBe(false);
  buttons.forEach((button) => {
    fireEvent.click(button);
  });
  expect(screen.getByLabelText('Row text')).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Remove logo' })).toBeInTheDocument();
  expect(screen.queryByRole('group', { name: 'Row 2' })).not.toBeInTheDocument();
  expect(texts[0]).toHaveFocus();

  saved.reject(new Error('offline'));
  await screen.findByRole('alert');
  texts.forEach((field) => {
    expect(field).not.toHaveAttribute('readonly');
  });
  expect(screen.getByRole('option', { name: 'Two' })).toBeEnabled();
  fireEvent.click(checkbox);
  expect(checkbox).toBeChecked();
  expect(fireEvent.click(logo)).toBe(true);
  fireEvent.click(screen.getByRole('button', { name: 'Add row' }));
  expect(screen.getByRole('group', { name: 'Row 2' })).toBeInTheDocument();
});
