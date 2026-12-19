import { screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { expect, test, vi } from 'vitest';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { routes } from './routes';

vi.mock('../api');

test('shows the system info page at /', () => {
  renderWithQueryClient(<RouterProvider router={createMemoryRouter(routes)} />);

  expect(screen.getByRole('heading', { name: 'NCM' })).toBeInTheDocument();
});
