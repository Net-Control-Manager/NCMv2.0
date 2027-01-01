import { screen } from '@testing-library/react';
import { afterEach, expect, test, vi } from 'vitest';
import { useRichTextParts } from '../hooks/useRichTextParts';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { RichText } from './RichText';
// Loaded before the tests: the first time, it can take longer than a test waits.
import './richTextParts';

vi.mock('../hooks/useRichTextParts', { spy: true });

afterEach(() => {
  vi.restoreAllMocks();
});

test('A35_AC5_aTextIsShownWithItsFormattingAndCannotBeChanged', async () => {
  renderWithQueryClient(
    <RichText html="<h3>Hi</h3><p>This is <strong>W1AW</strong></p>" label="Preamble" />,
  );

  const text = await screen.findByRole('group', { name: 'Preamble' });
  expect(text).toHaveAttribute('contenteditable', 'false');
  expect(text).not.toHaveAttribute('tabindex');
  expect(screen.queryByRole('textbox')).not.toBeInTheDocument();
  expect(screen.getByRole('heading', { level: 3, name: 'Hi' })).toBeInTheDocument();
  expect(screen.getByText('W1AW').tagName).toBe('STRONG');
  expect(document.querySelector('style')).toBeNull();
});

/** As if something harmful had come into the database in another way. */
test('A35_AC5_whateverIsStoredOnlyTheAllowedFormattingIsShown', async () => {
  const html =
    '<p onclick="alert(1)" style="color:red">a<script>alert(1)</script><img src="x" onerror="alert(1)">' +
    '<a href="javascript:alert(1)">b</a></p><iframe src="https://example.org"></iframe><svg><a>c</a></svg>';
  renderWithQueryClient(<RichText html={html} label="Preamble" />);

  const text = await screen.findByRole('group', { name: 'Preamble' });
  expect(text.querySelectorAll('script, img, a, iframe, svg')).toHaveLength(0);
  expect(text.innerHTML).not.toMatch(/onclick|style|alert|javascript/);
  expect(text).toHaveTextContent(/^ab/);
});

test('A35_AC5_ifTheCodeCannotBeLoadedThePageSaysSoAndNeverShowsTheHtml', () => {
  vi.mocked(useRichTextParts).mockReturnValue({
    data: undefined,
    isError: true,
  } as ReturnType<typeof useRichTextParts>);
  renderWithQueryClient(<RichText html="<p>secret</p>" label="Preamble" />);

  expect(screen.getByRole('alert')).toHaveTextContent('This text could not be loaded.');
  expect(screen.queryByText(/secret/)).not.toBeInTheDocument();
});
