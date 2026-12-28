import type { RouteObject } from 'react-router';
import { ExternalServiceKeysPage } from '../features/external-service-keys/components/ExternalServiceKeysPage';
import { AdminLoginPage } from '../features/login/components/AdminLoginPage';
import { SystemInfoPage } from '../features/system/components/SystemInfoPage';
import { AppLayout } from './AppLayout';
import { ProtectedRoute } from './ProtectedRoute';

export const routes: RouteObject[] = [
  {
    element: <AppLayout />,
    children: [
      { path: '/', element: <SystemInfoPage /> },
      { path: '/admin/login', element: <AdminLoginPage /> },
      {
        element: <ProtectedRoute account="ADMIN" />,
        children: [{ path: '/admin/external-service-keys', element: <ExternalServiceKeysPage /> }],
      },
    ],
  },
];
