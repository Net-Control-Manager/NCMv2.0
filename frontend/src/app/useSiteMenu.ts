import { useEffect, useRef, useState } from 'react';
import { useLocation } from 'react-router';

/** The menu of the NCM header on a phone (spec A2B.1 AC2). Any navigation closes it. */
export function useSiteMenu() {
  const { key } = useLocation();
  const [lastKey, setLastKey] = useState(key);
  const [isOpen, setIsOpen] = useState(false);
  const buttonRef = useRef<HTMLButtonElement>(null);

  if (key !== lastKey) {
    setLastKey(key);
    setIsOpen(false);
  }

  /** What was chosen gets hidden, so the focus moves to the button first. */
  function close() {
    if (!isOpen) return;
    buttonRef.current?.focus();
    setIsOpen(false);
  }

  function toggle() {
    setIsOpen(!isOpen);
  }

  useEffect(() => {
    if (!isOpen) return;
    function closeWithEscape(event: KeyboardEvent) {
      // A dialog of the page has used the key for itself.
      if (event.key !== 'Escape' || event.defaultPrevented) return;
      buttonRef.current?.focus();
      setIsOpen(false);
    }
    document.addEventListener('keydown', closeWithEscape);
    return () => {
      document.removeEventListener('keydown', closeWithEscape);
    };
  }, [isOpen]);

  return { isOpen, toggle, close, buttonRef };
}
