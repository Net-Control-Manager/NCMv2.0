import { fireEvent, render, screen } from '@testing-library/react';
import { expect, test, vi } from 'vitest';
import nginxRules from '../../../docker/nginx/ncm.conf.template?raw';
import framePage from '../../public/email-frame.html?raw';
import { EmailFrame } from './EmailFrame';

/** What the frame page is sent. */
function spyOnMessages() {
  const frame = screen.getByTitle<HTMLIFrameElement>('Email');
  if (!frame.contentWindow) throw new Error('The frame has no window.');
  return { frame, postMessage: vi.spyOn(frame.contentWindow, 'postMessage') };
}

test('A27_AC27_theEmailGoesOnlyIntoTheSandboxedFramePage', () => {
  render(<EmailFrame title="Email" html="<p>first</p>" />);
  const { frame, postMessage } = spyOnMessages();

  expect(frame).toHaveAttribute('src', '/email-frame.html');
  expect(frame).toHaveAttribute('sandbox', 'allow-scripts');
  expect(frame).not.toHaveAttribute('srcdoc');
  fireEvent.load(frame);
  expect(postMessage).toHaveBeenLastCalledWith('<p>first</p>', '*');
  expect(screen.queryByText('first')).not.toBeInTheDocument();
});

test('A27_AC25_theFrameShowsEachNewEmailAndKeepsTheLastOneWithoutANewOne', () => {
  const { rerender } = render(<EmailFrame title="Email" html="<p>first</p>" />);
  const { postMessage } = spyOnMessages();

  rerender(<EmailFrame title="Email" html="<p>second</p>" />);
  rerender(<EmailFrame title="Email" html={undefined} />);

  expect(postMessage.mock.calls).toEqual([['<p>second</p>', '*']]);
});

/** If this fails, the frame stays empty: put the new hash into docker/nginx/ncm.conf.template. */
test('A27_AC27_nginxAllowsExactlyTheScriptOfTheFramePage', async () => {
  // Browsers read every line break as a single one before they compare.
  const page = framePage.replaceAll('\r\n', '\n');
  const script = /<script>([^]*)<\/script>/.exec(page)?.[1] ?? '';
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(script));
  const hash = btoa(String.fromCharCode(...new Uint8Array(digest)));

  expect(nginxRules.match(/'sha256-[^']+'/g)).toEqual([`'sha256-${hash}'`]);
});
