import { QueryClientProvider } from '@tanstack/react-query';
import { createBrowserRouter, RouterProvider } from 'react-router';
import { takeLinkTokenFromAddress } from '../lib/linkToken';
import { ImpersonationBanner } from './ImpersonationBanner';
import { createQueryClient } from './queryClient';
import { routes } from './routes';

const queryClient = createQueryClient();
takeLinkTokenFromAddress();
const router = createBrowserRouter(routes);

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <ImpersonationBanner />
      <RouterProvider router={router} />
    </QueryClientProvider>
  );
}
