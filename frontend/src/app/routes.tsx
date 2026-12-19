import type { RouteObject } from 'react-router';
import { SystemInfoPage } from '../features/system/components/SystemInfoPage';
import { AppLayout } from './AppLayout';

export const routes: RouteObject[] = [
  { element: <AppLayout />, children: [{ path: '/', element: <SystemInfoPage /> }] },
];
