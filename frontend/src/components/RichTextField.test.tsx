import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { expect, test, vi } from 'vitest';
import { z } from 'zod';
import { useSchemaForm } from '../hooks/useSchemaForm';
import { MAX_RICH_TEXT_CHARACTERS, richTextRule } from '../lib/richText';
import { paste, press } from '../testing/form';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { Form } from './Form';
import { MAX_PASTED_CHARACTERS } from './refusedPaste';
import { RichTextField } from './RichTextField';
// Loaded before the tests: the first time, it can take longer than a test waits.
import './richTextParts';

const schema = z.object({ text: richTextRule('Enter the text.') });
type Save = (values: z.infer<typeof schema>) => Promise<void>;

function TestForm({ text, onSave }: { text: string; onSave: Save }) {
  const form = useSchemaForm(schema, { text });
  return (
    <Form form={form} onSubmit={onSave} submitLabel="Save">
      <RichTextField name="text" label="Text" />
      <p>{form.formState.isDirty ? 'changed' : 'unchanged'}</p>
    </Form>
  );
}

async function openEditor(text = '') {
  const onSave = vi.fn<Save>(() => Promise.resolve());
  renderWithQueryClient(<TestForm text={text} onSave={onSave} />);
  const editor = await screen.findByRole('textbox', { name: 'Text' });
  return { editor, onSave };
}

async function expectSaved(onSave: ReturnType<typeof vi.fn<Save>>, text: string) {
  press(/Save/);
  await waitFor(() => {
    expect(onSave).toHaveBeenCalledOnce();
  });
  expect(onSave.mock.lastCall?.[0]).toEqual({ text });
}

test('A35_AC3_theButtonsHaveNamesAndChangeTheText', async () => {
  const { onSave } = await openEditor('<p>Good evening</p>');
  const toolbar = screen.getByRole('group', { name: 'Formatting' });
  const names = within(toolbar)
    .getAllByRole('button')
    .map((button) => button.textContent);
  expect(names).toEqual([
    'Bold',
    'Italic',
    'Underline',
    'Bulleted list',
    'Numbered list',
    'Heading',
    'Subheading',
  ]);

  press('Heading');
  await waitFor(() => {
    expect(screen.getByRole('button', { name: 'Heading' })).toHaveAttribute('aria-pressed', 'true');
  });
  expect(screen.getByRole('heading', { level: 3, name: 'Good evening' })).toBeInTheDocument();
  press('Subheading');
  expect(screen.getByRole('heading', { level: 4, name: 'Good evening' })).toBeInTheDocument();
  press('Subheading');
  press('Numbered list');
  await waitFor(() => {
    expect(screen.getByRole('button', { name: 'Numbered list' })).toHaveAttribute(
      'aria-pressed',
      'true',
    );
  });
  expect(screen.getByRole('button', { name: 'Heading' })).toHaveAttribute('aria-pressed', 'false');

  await expectSaved(onSave, '<ol><li><p>Good evening</p></li></ol>');
});

/** The classes that give the text its look would count as characters, and NCM removes them. */
test('A35_AC3_whatNobodyChangedStaysExactlyAsItWasSaved', async () => {
  const text =
    '<h3>Hi</h3><h4>To all</h4><p>a  b <strong>c</strong><em>d</em><u>e</u><br>f &lt;p class="x"&gt; &amp;nbsp;</p>' +
    '<p></p><ol><li><p>one</p><ul><li><p>two</p></li></ul></li></ol>';
  const { onSave } = await openEditor(text);

  press('Heading');
  expect(screen.getByText('changed')).toBeInTheDocument();
  press('Heading');
  expect(await screen.findByText('unchanged')).toBeInTheDocument();
  await expectSaved(onSave, text);
});

test('A35_AC2_whatIsTypedAndUndoneIsNoChange', async () => {
  const { editor } = await openEditor();

  paste(editor, { 'text/plain': 'Hi' });
  expect(await screen.findByText('changed')).toBeInTheDocument();
  fireEvent.keyDown(editor, { key: 'z', ctrlKey: true });

  expect(await screen.findByText('unchanged')).toBeInTheDocument();
  expect(editor).toHaveTextContent(/^$/);
});

test('A35_AC3_fromAPastedPageOnlyTheAllowedFormattingStays', async () => {
  const { editor, onSave } = await openEditor();

  paste(editor, {
    'text/html':
      '<html><head><style>p{color:red}</style></head><body><h1 style="color:red">Top</h1>' +
      '<h6>Low</h6><p class="MsoNormal" style="font-size:40pt"><b>Bold</b> <i>it</i> ' +
      '<span style="text-decoration:underline">under</span><o:p></o:p> <s>old</s> ' +
      '<a href="https://example.org">link</a><img src="https://example.org/x.png"></p>' +
      '<ol start="4" type="a"><li>four</li></ol><script>alert(1)</script>' +
      '<table><tr><th>head</th><td>cell</td><td>second</td><td><p>other</p></td></tr></table></body></html>',
    'text/plain': 'not used',
  });

  await expectSaved(
    onSave,
    '<h3>Top</h3><h4>Low</h4><p><strong>Bold</strong> <em>it</em> <u>under</u> old link</p>' +
      '<ol><li><p>four</p></li></ol><p>head</p><p>cell</p><p>second</p><p>other</p>',
  );
});

/** Google Docs puts all of it into a `<b>` that isn't bold, and writes its formatting as styles. */
test('A35_AC3_formattingThatGoogleDocsWritesAsAStyleStays', async () => {
  const { editor, onSave } = await openEditor();

  paste(editor, {
    'text/html':
      '<style>i{color:red}</style><b style="font-weight:normal;" id="docs-internal-guid-1">' +
      '<h2 style="font-weight:700">Top</h2><p title="a > b" style="margin:0">' +
      '<span style="font-size:11pt;font-weight:700;font-style:italic;text-decoration:underline">' +
      "all</span><span style='font-weight:400;font-style:normal;text-decoration:none'> none</span>" +
      '<b style="mso-bidi-font-weight:normal"> bold</b></p></b>',
  });

  await expectSaved(
    onSave,
    '<h3>Top</h3><p><strong><em><u>all</u></em></strong> none<strong> bold</strong></p>',
  );
});

/** Some programs copy only the cells. */
test('A35_AC3_cellsWithoutTheirTableBecomeLinesToo', async () => {
  const { editor, onSave } = await openEditor();

  paste(editor, { 'text/html': '<td style="font-weight:700">one</td><td>two</td>' });

  await expectSaved(onSave, '<p><strong>one</strong></p><p>two</p>');
});

/** A web page could put this on the clipboard. Whoever pastes it must not lose what they typed. */
test('A35_AC3_aPastedTextMadeOnPurposeDoesNotFreezeThePage', async () => {
  const { editor, onSave } = await openEditor('<p>typed</p>');

  paste(editor, { 'text/html': '<a'.repeat(MAX_PASTED_CHARACTERS / 2) });

  await expectSaved(onSave, '<p>typed</p>');
});

test.each(['text/html', 'text/plain'])('A35_AC3_far too much %s is refused', async (type) => {
  const { editor, onSave } = await openEditor('<p>typed</p>');

  paste(editor, { [type]: 'x'.repeat(MAX_PASTED_CHARACTERS + 1) });

  const message = /^That is too much to paste at once/;
  expect(await screen.findByText(message)).toBeInTheDocument();
  expect(editor).toHaveTextContent(/^typed$/);
  paste(editor, { [type]: 'un' });
  await waitFor(() => {
    expect(screen.queryByText(message)).not.toBeInTheDocument();
  });
  await expectSaved(onSave, '<p>untyped</p>');
});

/** Otherwise the editor has the browser paste it into the page, which NCM's security rules block. */
test('A35_AC5_aPictureFromTheClipboardNeverGetsIntoThePage', async () => {
  const { editor } = await openEditor('<p>typed</p>');

  paste(editor, {});

  expect(editor.parentElement?.children).toHaveLength(1);
  expect(editor).toHaveTextContent(/^typed$/);
});

test('A35_AC3_aClickOnTheLabelGivesTheEditorTheFocus', async () => {
  const { editor } = await openEditor('<p>typed</p>');

  fireEvent.click(screen.getByText('Text'));

  await waitFor(() => {
    expect(editor).toHaveFocus();
  });
});

test('A35_AC3_signsInAPlainTextAreNoFormatting', async () => {
  const { editor, onSave } = await openEditor();

  paste(editor, { 'text/plain': '**This** is <b>W1AW</b>\n# one' });

  await expectSaved(onSave, '<p>**This** is &lt;b&gt;W1AW&lt;/b&gt;</p><p># one</p>');
});

/** Otherwise nobody with a keyboard could leave the editor. */
test('A35_AC3_tabIsLeftToTheBrowserAlsoInAList', async () => {
  const { editor } = await openEditor('<ul><li><p>one</p></li><li><p>two</p></li></ul>');

  for (const shiftKey of [false, true]) {
    expect(fireEvent.keyDown(editor, { key: 'Tab', keyCode: 9, shiftKey })).toBe(true);
  }
});

test('A35_AC3_anEmptyTextIsRefusedAtTheFieldWhichGetsTheFocus', async () => {
  const { editor, onSave } = await openEditor('<p></p><ul><li><p>&nbsp; </p></li></ul>');

  press(/Save/);

  const message = await screen.findByText('Enter the text.');
  expect(editor).toHaveAttribute('aria-invalid', 'true');
  expect(editor).toHaveAttribute('aria-describedby', message.id);
  await waitFor(() => {
    expect(editor).toHaveFocus();
  });
  expect(onSave).not.toHaveBeenCalled();
});

test('A35_AC4_aTextThatIsTooLongIsNotSent', async () => {
  const most = `<p>${'x'.repeat(MAX_RICH_TEXT_CHARACTERS - 7)}</p>`;
  const { editor, onSave } = await openEditor(most);
  expect(screen.getByText('20,000 of 20,000 characters, with formatting')).toBeInTheDocument();
  expect(screen.getByRole('status')).toBeEmptyDOMElement();

  paste(editor, { 'text/plain': '&' });

  expect(await screen.findByText('20,005 of 20,000 characters, with formatting')).toBeVisible();
  expect(screen.getByRole('status')).toHaveTextContent('The text is too long now.');
  press(/Save/);
  expect(
    await screen.findByText('The text is too long. Shorten it before you save.'),
  ).toBeInTheDocument();
  expect(onSave).not.toHaveBeenCalled();
});

test('A35_AC2_whileSavingTheTextCannotBeChangedAndKeepsTheFocus', async () => {
  let finish: () => void = vi.fn();
  const { editor, onSave } = await openEditor('<p>Hi</p>');
  onSave.mockImplementation(
    () =>
      new Promise((resolve) => {
        finish = resolve;
      }),
  );
  editor.focus();
  press(/Save/);

  await waitFor(() => {
    expect(editor).toHaveAttribute('contenteditable', 'false');
  });
  expect(editor).toHaveAttribute('aria-readonly', 'true');
  expect(editor).toHaveAttribute('tabindex', '0');
  expect(editor).toHaveFocus();
  press('Heading');
  paste(editor, { 'text/plain': 'late' });
  expect(editor).toHaveTextContent(/^Hi$/);
  expect(screen.queryByRole('heading')).not.toBeInTheDocument();

  finish();
  await waitFor(() => {
    expect(editor).toHaveAttribute('contenteditable', 'true');
  });
});

test('A35_AC5_noStyleElementIsAddedWhichTheSecurityRulesWouldBlock', async () => {
  const { editor } = await openEditor('<p>Hi</p>');

  expect(document.querySelector('style')).toBeNull();
  expect(editor.outerHTML).not.toContain('style=');
});
