import { screen } from '@testing-library/react';
import { expect, test, vi } from 'vitest';
import { getSystemInfo } from '../../../api';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { SystemInfoPage } from './SystemInfoPage';

vi.mock('../../../api');

function apiReturnsVersion(version: string) {
  vi.mocked(getSystemInfo).mockResolvedValue({
    data: { name: 'NCM', version },
    request: new Request('https://ncm.test'),
    response: new Response(),
  });
}

test('shows the version from the API', async () => {
  apiReturnsVersion('1.2.3');

  renderWithQueryClient(<SystemInfoPage />);

  expect(await screen.findByText('Version 1.2.3')).toBeInTheDocument();
});

test('says so when the version cannot be loaded', async () => {
  vi.mocked(getSystemInfo).mockRejectedValue(new Error('offline'));

  renderWithQueryClient(<SystemInfoPage />);

  expect(await screen.findByRole('alert')).toHaveTextContent('The version could not be loaded.');
});
