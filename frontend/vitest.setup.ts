import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach, vi } from 'vitest';

/** jsdom has no layout, so no size ever changes there. */
class ResizeObserverOfJsdom {
  observe() {
    return undefined;
  }
  unobserve() {
    return undefined;
  }
  disconnect() {
    return undefined;
  }
}
vi.stubGlobal('ResizeObserver', ResizeObserverOfJsdom);

// The editor for rich text asks where a part of its text stands.
Range.prototype.getClientRects = () => document.createElement('div').getClientRects();
Range.prototype.getBoundingClientRect = () => new DOMRect();

afterEach(cleanup);

// With two blockers, the router asks only one of them, so typed text can get lost (docs/UI.md §9).
const { warn } = console;
console.warn = (...texts: unknown[]) => {
  if (String(texts[0]).includes('only supports one blocker')) throw new Error(String(texts[0]));
  warn(...texts);
};
