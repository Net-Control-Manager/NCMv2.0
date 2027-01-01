import { createMemoryRouter, RouterProvider } from 'react-router';
import { renderWithQueryClient } from '../../testing/renderWithQueryClient';
import { GroupPage } from './components/GroupPage';

/** For tests: the page of a Group at an address, after another page. */
export function openGroupPage(path: string) {
  const router = createMemoryRouter(
    [
      { path: '/groups', element: <h1>My Groups</h1> },
      { path: '/groups/:groupId/:section?', element: <GroupPage /> },
    ],
    { initialEntries: ['/groups', path] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}
