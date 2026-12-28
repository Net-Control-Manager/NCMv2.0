import { fireEvent, render, screen } from '@testing-library/react';
import { afterEach, expect, test, vi } from 'vitest';
import { CopyCodesButton } from './CopyCodesButton';

afterEach(() => {
  vi.unstubAllGlobals();
});

function copyWith(writeText: (text: string) => Promise<void>) {
  vi.stubGlobal('navigator', { clipboard: { writeText } });
  render(<CopyCodesButton codes={['AAAA', 'BBBB']} />);
  fireEvent.click(screen.getByRole('button', { name: 'Copy codes' }));
}

test('copies one code per line and says so', async () => {
  const writeText = vi.fn(() => Promise.resolve());

  copyWith(writeText);

  expect(await screen.findByRole('button', { name: 'Copied' })).toBeInTheDocument();
  expect(writeText).toHaveBeenCalledWith('AAAA\nBBBB');
});

test('says so when the browser refuses to copy', async () => {
  copyWith(() => Promise.reject(new Error('denied')));

  expect(await screen.findByRole('button', { name: /Copying failed/ })).toBeInTheDocument();
});
