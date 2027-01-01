import { act } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { expect, test, vi } from 'vitest';
import { UnsavedWorkGuard } from '../components/UnsavedWorkGuard';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { useCloseQuestion } from './useCloseQuestion';

function SavingDialog({ onClose }: { onClose: () => void }) {
  useCloseQuestion({ isChanged: false, isBusy: true, hasAddress: true, onClose });
  return null;
}

test('A34_AC2_backStaysWhileADialogSavesAlsoIfNothingWasChanged', async () => {
  const onClose = vi.fn();
  const page = (
    <UnsavedWorkGuard isSamePage={() => false}>
      <SavingDialog onClose={onClose} />
    </UnsavedWorkGuard>
  );
  const router = createMemoryRouter(
    [
      { path: '/before', element: null },
      { path: '/page', element: page },
    ],
    { initialEntries: ['/before', '/page?dialog'] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);

  await act(() => router.navigate(-1));

  expect(router.state.location.pathname).toBe('/page');
  expect(onClose).not.toHaveBeenCalled();
});
