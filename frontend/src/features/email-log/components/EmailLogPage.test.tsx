import { act, fireEvent, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import {
  type EmailLogResponse,
  type EmailLogSummaryResponse,
  getLoggedEmail,
  searchEmailLog,
} from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { pageOf } from '../../../testing/pages';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { EmailLogPage } from './EmailLogPage';

vi.mock('../../../api');

const SUMMARY: EmailLogSummaryResponse = {
  id: '7d4f0f63-0000-4000-8000-000000000001',
  createdAt: '2026-12-29T18:00:00Z',
  status: 'FAILED',
  sender: 'ncm@example.org',
  toAddresses: ['operator@example.org'],
  subject: 'Reset your password',
  templateKey: 'password-reset',
};
const EMAIL: EmailLogResponse = {
  ...SUMMARY,
  statusChangedAt: SUMMARY.createdAt,
  ccAddresses: [],
  bccAddresses: [],
  attachments: [],
  failureReason: 'HTTP 401',
  htmlBody: '<p>[hidden]</p>',
  textBody: 'Your link: [hidden]',
};

function emailsAre(...emails: EmailLogSummaryResponse[]) {
  vi.mocked(searchEmailLog).mockResolvedValue(answer(pageOf(emails)));
}

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN');
  emailsAre(SUMMARY);
  vi.mocked(getLoggedEmail).mockResolvedValue(answer(EMAIL));
});

afterEach(() => {
  vi.useRealTimers();
});

test('AC24_emailsAreSearchedAndOpened', async () => {
  renderWithQueryClient(<EmailLogPage />);
  expect(await screen.findByRole('cell', { name: 'operator@example.org' })).toBeInTheDocument();

  await fill('To, subject or template', 'operator');
  press(/Search/);
  fireEvent.change(screen.getByRole('combobox', { name: 'Status' }), {
    target: { value: 'FAILED' },
  });

  await vi.waitFor(() => {
    expect(searchEmailLog).toHaveBeenLastCalledWith(
      expect.objectContaining({
        body: { text: 'operator', status: 'FAILED' },
        query: { page: 0, sort: ['createdAt,desc'] },
      }),
    );
  });
  fireEvent.click(await screen.findByRole('button', { name: 'Open' }));

  const dialog = within(await screen.findByRole('dialog', { name: 'Email' }));
  expect(await dialog.findByText('HTTP 401')).toBeInTheDocument();
  expect(dialog.getByText('Your link: [hidden]')).toBeInTheDocument();
  expect(dialog.getByTitle('The email')).toHaveAttribute('src', '/email-frame.html');
  expect(dialog.queryByText('Cc')).not.toBeInTheDocument();
});

test('AC24_theListRefreshesEvery10SecondsWithoutClosingAnOpenedEmail', async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true });
  renderWithQueryClient(<EmailLogPage />);
  fireEvent.click(await screen.findByRole('button', { name: 'Open' }));
  await screen.findByText('HTTP 401');
  emailsAre({ ...SUMMARY, id: '7d4f0f63-0000-4000-8000-000000000002', subject: 'A newer email' });

  await act(() => vi.advanceTimersByTimeAsync(10_000));

  expect(await screen.findByText('A newer email')).toBeInTheDocument();
  expect(screen.getByRole('dialog', { name: 'Email' })).toHaveTextContent('HTTP 401');
});
