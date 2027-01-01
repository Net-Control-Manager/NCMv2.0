import { createMemoryRouter, RouterProvider } from 'react-router';
import { renderWithQueryClient } from '../../testing/renderWithQueryClient';
import { AdminGroupPage } from './components/AdminGroupPage';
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

/** For tests: the page of a Group in the admin portal, after the list of Groups. */
export function openAdminGroupPage(path: string) {
  const router = createMemoryRouter(
    [
      { path: '/admin/groups', element: <h1>Groups</h1> },
      { path: '/admin/groups/:groupId/:section?', element: <AdminGroupPage /> },
    ],
    { initialEntries: ['/admin/groups', path] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}
