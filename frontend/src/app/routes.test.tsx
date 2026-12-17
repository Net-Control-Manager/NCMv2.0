import { render, screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { expect, test } from 'vitest';
import { routes } from './routes';

test('shows the system info page at /', () => {
  render(<RouterProvider router={createMemoryRouter(routes)} />);

  expect(screen.getByRole('heading', { name: 'NCM' })).toBeInTheDocument();
});
