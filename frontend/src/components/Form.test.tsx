import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { expect, test, vi } from 'vitest';
import { z } from 'zod';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { Form } from './Form';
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
