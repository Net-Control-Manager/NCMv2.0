import type { RouteObject } from 'react-router';
import { SystemInfoPage } from '../features/system/components/SystemInfoPage';

export const routes: RouteObject[] = [{ path: '/', element: <SystemInfoPage /> }];
