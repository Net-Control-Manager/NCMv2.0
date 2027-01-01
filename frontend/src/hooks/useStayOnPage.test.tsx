import { screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { expect, test, vi } from 'vitest';
import { UnsavedWorkGuard } from '../components/UnsavedWorkGuard';
import { renderWithQueryClient } from '../testing/renderWithQueryClient';
import { useCloseQuestion } from './useCloseQuestion';
import { useStayOnPage } from './useStayOnPage';

function SecondBlocker() {
  useStayOnPage();
  return null;
}

function DialogWithQuestion() {
  useCloseQuestion({ isChanged: true, isBusy: false, hasAddress: false, onClose: vi.fn() });
  return null;
}

test.each([
  ['anotherBlocker', <SecondBlocker key="blocker" />, 'The UnsavedWorkGuard around this asks'],
  [
    'aSecondDialogWithAQuestion',
    [<DialogWithQuestion key="first" />, <DialogWithQuestion key="second" />],
    'Another open dialog has a question already',
  ],
])('A34_AC2_aPageWithAGuardRefuses_%s', async (_, content, message) => {
  vi.spyOn(console, 'error').mockImplementation(() => undefined);
  const router = createMemoryRouter([
    {
      path: '/',
      element: <UnsavedWorkGuard isSamePage={() => false}>{content}</UnsavedWorkGuard>,
    },
  ]);

  renderWithQueryClient(<RouterProvider router={router} />);

  expect(await screen.findByText(message)).toBeInTheDocument();
});
