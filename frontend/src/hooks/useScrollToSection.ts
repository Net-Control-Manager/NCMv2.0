import { useEffect, useRef } from 'react';

/** How much of the window must be above a section before NCM scrolls to it. */
const LOW_IN_THE_WINDOW = 0.75;

/**
 * Scrolls to the section that was just chosen if it is too far down to be noticed, as on a phone.
 * Give the ref to the element around the sections. Opening the page doesn't scroll.
 */
export function useScrollToSection(section: string) {
  const ref = useRef<HTMLDivElement>(null);
  const shownSection = useRef(section);

  useEffect(() => {
    if (shownSection.current === section) return;
    shownSection.current = section;
    const top = ref.current?.getBoundingClientRect().top ?? 0;
    if (top > window.innerHeight * LOW_IN_THE_WINDOW) ref.current?.scrollIntoView();
  }, [section]);

  return ref;
}
