import type { RouteObject } from 'react-router';
import { LoadingPage } from '../components/LoadingPage';
import { SystemInfoPage } from '../features/system/components/SystemInfoPage';
import { AppLayout } from './AppLayout';
import { PageError } from './PageError';
import { ProtectedRoute } from './ProtectedRoute';

/** Every page but the home page is loaded when it is first opened, so NCM starts faster. */
export const routes: RouteObject[] = [
  {
    element: <AppLayout />,
    hydrateFallbackElement: <LoadingPage />,
    errorElement: <PageError />,
    children: [
      { path: '/', element: <SystemInfoPage /> },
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
        element: <ProtectedRoute account="ADMIN" />,
        children: [
          {
            path: '/admin/external-service-keys',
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
