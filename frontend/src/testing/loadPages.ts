import type { RouteObject } from 'react-router';

/** Loads every page once. The first time, each is compiled, which can take longer than a test waits. */
export async function loadPages(pages: RouteObject[]): Promise<void> {
  await Promise.all(
    pages.map(async ({ lazy, children = [] }) => {
      if (typeof lazy === 'function') await lazy();
      await loadPages(children);
    }),
  );
}
