import { fireEvent, screen } from '@testing-library/react';

export async function fill(label: string, value: string) {
  fireEvent.change(await screen.findByLabelText(label, { selector: 'input' }), {
    target: { value },
  });
}

export function press(name: RegExp | string) {
  fireEvent.click(screen.getByRole('button', { name }));
}
