import { Outlet } from 'react-router';
import { SiteHeader } from './SiteHeader';

/** The frame of every page outside the admin portal (spec A2B.1 AC1). */
export function AppLayout() {
  return (
    <>
      <SiteHeader />
      <Outlet />
    </>
  );
}
