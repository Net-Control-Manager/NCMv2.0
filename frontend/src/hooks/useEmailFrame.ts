import { useEffect, useRef } from 'react';

/** Sends the email to the frame page, now and whenever that page is loaded again. */
export function useEmailFrame(html: string | undefined) {
  const frameRef = useRef<HTMLIFrameElement>(null);

  function showEmail() {
    // The sandbox takes the frame's origin away, so there is none to name. NCM's own rules let the
    // frame load only NCM's pages.
    if (html !== undefined) frameRef.current?.contentWindow?.postMessage(html, '*');
  }

  useEffect(showEmail, [html]);

  return { frameRef, showEmail };
}
