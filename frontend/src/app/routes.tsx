import { type RouteObject } from 'react-router';
import { LoadingPage } from '../components/LoadingPage';
import { NotFoundPage } from '../components/NotFoundPage';
import { HomePage } from '../features/home/components/HomePage';
import { AppLayout } from './AppLayout';
import { PageError } from './PageError';
import { ProtectedRoute } from './ProtectedRoute';
import { SiteHeader } from './SiteHeader';

/** Every page but the home page, and the admin portal's layout, is loaded when it is first opened, so NCM starts faster. */
export const routes: RouteObject[] = [
  {
    element: <AppLayout />,
    hydrateFallbackElement: <LoadingPage />,
    // It replaces the layout, so it needs the header itself.
    errorElement: (
      <>
        <SiteHeader />
        <PageError />
      </>
    ),
    children: [
      { path: '/', element: <HomePage /> },
      {
        path: '/login',
        lazy: async () => ({
          Component: (await import('../features/login/components/LoginPage')).LoginPage,
        }),
      },
      {
        path: '/admin/login',
        lazy: async () => ({
          Component: (await import('../features/login/components/AdminLoginPage')).AdminLoginPage,
        }),
      },
      {
        path: '/admin/invitation',
        lazy: async () => ({
          Component: (await import('../features/admin-account/components/AdminInvitationPage'))
            .AdminInvitationPage,
        }),
      },
      {
        path: '/admin/confirm-email',
        lazy: async () => ({
          Component: (await import('../features/admin-account/components/ConfirmAdminEmailPage'))
            .ConfirmAdminEmailPage,
        }),
      },
      {
        path: '/signup',
        lazy: async () => ({
          Component: (await import('../features/sign-up/components/SignUpPage')).SignUpPage,
        }),
      },
      {
        path: '/signup/confirm',
        lazy: async () => ({
          Component: (await import('../features/sign-up/components/ConfirmSignUpPage'))
            .ConfirmSignUpPage,
        }),
      },
      {
        path: '/password-reset',
        lazy: async () => ({
          Component: (await import('../features/password-reset/components/UserPasswordResetPage'))
            .UserPasswordResetPage,
        }),
      },
      {
        path: '/admin/password-reset',
        lazy: async () => ({
          Component: (await import('../features/password-reset/components/AdminPasswordResetPage'))
            .AdminPasswordResetPage,
        }),
      },
      {
        path: '/password-reset/confirm',
        lazy: async () => ({
          Component: (
            await import('../features/password-reset/components/ConfirmPasswordResetPage')
          ).ConfirmPasswordResetPage,
        }),
      },
      {
        path: '/account/confirm-email',
        lazy: async () => ({
          Component: (await import('../features/account/components/ConfirmEmailChangePage'))
            .ConfirmEmailChangePage,
        }),
      },
      {
        path: '/account/deleted',
        lazy: async () => ({
          Component: (await import('../features/account/components/AccountDeletedPage'))
            .AccountDeletedPage,
        }),
      },
      {
        path: '/nets/sample',
        lazy: async () => ({
          Component: (await import('../features/net-console/components/NetConsolePage'))
            .NetConsolePage,
        }),
      },
      {
        element: <ProtectedRoute account="USER" />,
        children: [
          {
            path: '/groups',
            lazy: async () => ({
              Component: (await import('../features/groups/components/GroupsPage')).GroupsPage,
            }),
          },
          {
            // One route, so changing the section keeps the page.
            path: '/groups/:groupId/:section?',
            lazy: async () => ({
              Component: (await import('../features/groups/components/GroupPage')).GroupPage,
            }),
          },
          {
            path: '/groups/:groupId/templates/:netTemplateId',
            lazy: async () => ({
              Component: (await import('../features/groups/components/NetTemplatePage'))
                .NetTemplatePage,
            }),
          },
          {
            path: '/account',
            lazy: async () => ({
              Component: (await import('../features/account/components/AccountPage')).AccountPage,
            }),
          },
        ],
      },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
  {
    element: <ProtectedRoute account="ADMIN" />,
    hydrateFallbackElement: <LoadingPage />,
    errorElement: <PageError />,
    children: [
      {
        lazy: async () => ({
          Component: (await import('./AdminLayout')).AdminLayout,
        }),
        children: [
          {
            path: '/admin',
            lazy: async () => ({
              Component: (await import('../features/dashboard/components/DashboardPage'))
                .DashboardPage,
            }),
          },
          {
            path: '/admin/account',
            lazy: async () => ({
              Component: (await import('../features/admin-account/components/AdminAccountPage'))
                .AdminAccountPage,
            }),
          },
          {
            path: '/admin/users',
            lazy: async () => ({
              Component: (await import('../features/users/components/UsersPage')).UsersPage,
            }),
          },
          {
            path: '/admin/stations',
            lazy: async () => ({
              Component: (await import('../features/stations/components/StationsPage'))
                .StationsPage,
            }),
          },
          {
            path: '/admin/stations/sign-ins',
            lazy: async () => ({
              Component: (await import('../features/stations/components/StationSignInsPage'))
                .StationSignInsPage,
            }),
          },
          {
            path: '/admin/groups',
            lazy: async () => ({
              Component: (await import('../features/groups/components/AdminGroupsPage'))
                .AdminGroupsPage,
            }),
          },
          {
            path: '/admin/groups/types',
            lazy: async () => ({
              Component: (await import('../features/groups/components/DefaultEntriesPage'))
                .DefaultEntriesPage,
            }),
          },
          {
            path: '/admin/groups/:groupId/:section?',
            lazy: async () => ({
              Component: (await import('../features/groups/components/AdminGroupPage'))
                .AdminGroupPage,
            }),
          },
          {
            path: '/admin/logs/system',
            lazy: async () => ({
              Component: (await import('../features/system-log/components/SystemLogPage'))
                .SystemLogPage,
            }),
          },
          {
            path: '/admin/logs/email',
            lazy: async () => ({
              Component: (await import('../features/email-log/components/EmailLogPage'))
                .EmailLogPage,
            }),
          },
          {
            path: '/admin/logs/error',
            lazy: async () => ({
              Component: (await import('../features/system-errors/components/SystemErrorsPage'))
                .SystemErrorsPage,
            }),
          },
          {
            path: '/admin/logs/admin-actions',
            lazy: async () => ({
              Component: (await import('../features/admin-actions/components/AdminActionsPage'))
                .AdminActionsPage,
            }),
          },
          {
            path: '/admin/config/emails',
            lazy: async () => ({
              Component: (await import('../features/email-templates/components/EmailTemplatesPage'))
                .EmailTemplatesPage,
            }),
          },
          {
            path: '/admin/config/emails/layout',
            lazy: async () => ({
              Component: (await import('../features/email-templates/components/EmailLayoutPage'))
                .EmailLayoutPage,
            }),
          },
          {
            path: '/admin/config/emails/:templateKey',
            lazy: async () => ({
              Component: (await import('../features/email-templates/components/EmailTemplatePage'))
                .EmailTemplatePage,
            }),
          },
          {
            path: '/admin/config/users',
            lazy: async () => ({
              Component: (await import('../features/admin-users/components/AdminUsersPage'))
                .AdminUsersPage,
            }),
          },
          {
            path: '/admin/config/keys',
            lazy: async () => ({
              Component: (
                await import('../features/external-service-keys/components/ExternalServiceKeysPage')
              ).ExternalServiceKeysPage,
            }),
          },
        ],
      },
    ],
  },
];
