import { fireEvent, screen } from '@testing-library/react';

export async function fill(label: string, value: string) {
  fireEvent.change(await screen.findByLabelText(label, { selector: 'input' }), {
    target: { value },
  });
}

export function press(name: RegExp | string) {
  fireEvent.click(screen.getByRole('button', { name }));
}

/** Like a browser after Ctrl+V, for a `RichTextField`. */
export function paste(editor: HTMLElement, content: Record<string, string>) {
  fireEvent.paste(editor, {
    clipboardData: {
      types: Object.keys(content),
      files: [],
      getData: (type: string) => content[type] ?? '',
    },
  });
}
