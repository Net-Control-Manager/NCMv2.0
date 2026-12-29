import { QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { beforeEach, expect, test, vi } from 'vitest';
import { enterSecondFactor, listKeyStatuses, updateKey } from '../../../api';
import { createQueryClient } from '../../../app/queryClient';
import { visitorIs } from '../../../testing/mockedApi';
import { ExternalServiceKeysPage } from './ExternalServiceKeysPage';

vi.mock('../../../api');

const HTTP = { request: new Request('https://ncm.test'), response: new Response() };
const CHANGED_AT = '2026-12-28T15:04:00Z';
const API_KEY = { name: 'SMTP2GO_API_KEY', isSet: true, updatedAt: CHANGED_AT } as const;
const SENDER_ADDRESS = { name: 'SMTP2GO_SENDER_ADDRESS', isSet: false } as const;
const CODE_MISSING = { code: 'RECENT_CODE_REQUIRED', detail: 'Enter a code.' };

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN', 'NONE', ['TOTP', 'RECOVERY_CODE']);
  vi.mocked(listKeyStatuses).mockResolvedValue({ data: [API_KEY, SENDER_ADDRESS], ...HTTP });
  vi.mocked(updateKey).mockResolvedValue({ data: API_KEY, ...HTTP });
  vi.mocked(enterSecondFactor).mockResolvedValue({ data: undefined, ...HTTP });
});

async function openPage(panelName = /API key/) {
  const queryClient = createQueryClient();
  render(
    <QueryClientProvider client={queryClient}>
      <ExternalServiceKeysPage />
    </QueryClientProvider>,
  );
  return { queryClient, panel: within(await screen.findByRole('region', { name: panelName })) };
}

type Panel = Awaited<ReturnType<typeof openPage>>['panel'];

function save(panel: Panel, value: string) {
  fireEvent.change(panel.getByLabelText('New value'), { target: { value } });
  fireEvent.click(panel.getByRole('button', { name: /Save/ }));
}

async function enterCode(code: string) {
  fireEvent.change(await screen.findByLabelText('Code from your app'), { target: { value: code } });
  fireEvent.click(screen.getByRole('button', { name: /Continue/ }));
}

test('AC19_showsWhetherEachKeyIsSetAndWhenItChanged', async () => {
  const { panel } = await openPage();

  expect(panel.getByRole('status')).toHaveTextContent(/^This key is set\. Last changed .*2026/);
  expect(panel.getByRole('status').querySelector('time')).toHaveAttribute('datetime', CHANGED_AT);
  const senderPanel = within(screen.getByRole('region', { name: /sender address/ }));
  expect(senderPanel.getByRole('status')).toHaveTextContent('This key is not set.');
});

test('A24_AC1_hasTheTomTomAndWhat3wordsKeys', async () => {
  vi.mocked(listKeyStatuses).mockResolvedValue({
    data: [
      { name: 'TOMTOM_API_KEY', isSet: true, updatedAt: CHANGED_AT },
      { name: 'WHAT3WORDS_API_KEY', isSet: false },
    ],
    ...HTTP,
  });
  await openPage(/TomTom/);

  const tomTom = within(screen.getByRole('region', { name: 'TomTom API key' }));
  expect(tomTom.getByRole('status')).toHaveTextContent(/^This key is set/);
  const what3words = within(screen.getByRole('region', { name: 'what3words API key' }));
  expect(what3words.getByRole('status')).toHaveTextContent('This key is not set.');
});

test('AC19_theFieldIsEmptyAndNotALoginForTheBrowser', async () => {
  const { panel } = await openPage();

  const field = panel.getByLabelText('New value');
  expect(field).toHaveValue('');
  expect(field).toHaveProperty('type', 'text');
  expect(field).toHaveAttribute('autocomplete', 'off');
  expect(field).toHaveClass(/masked/);
});

test('AC19_forgetsTheValueAfterSavingIt', async () => {
  const { panel, queryClient } = await openPage();

  save(panel, ' made-up-key ');

  await waitFor(() => {
    expect(panel.getByRole('status')).toHaveTextContent(/^Saved\./);
  });
  expect(updateKey).toHaveBeenCalledExactlyOnceWith({
    path: { name: 'SMTP2GO_API_KEY' },
    body: { value: 'made-up-key' },
  });
  expect(panel.getByLabelText('New value')).toHaveValue('');
  await waitFor(() => {
    expect(panel.getByLabelText('New value')).toHaveFocus();
  });
  expect(listKeyStatuses).toHaveBeenCalledTimes(2);
  await waitFor(() => {
    expect(queryClient.getMutationCache().getAll()).toEqual([]);
  });
});

test('AC17_asksForACodeAndThenFinishesTheChangeByItself', async () => {
  vi.mocked(updateKey).mockRejectedValueOnce(CODE_MISSING);
  const { panel } = await openPage();
  save(panel, 'made-up-key');
  await screen.findByRole('dialog', { name: "Confirm it's you" });

  await enterCode('123456');

  await waitFor(() => {
    expect(panel.getByRole('status')).toHaveTextContent(/^Saved\./);
  });
  expect(enterSecondFactor).toHaveBeenCalledWith({ body: { method: 'TOTP', code: '123456' } });
  expect(updateKey).toHaveBeenCalledTimes(2);
  expect(updateKey).toHaveBeenLastCalledWith({
    path: { name: 'SMTP2GO_API_KEY' },
    body: { value: 'made-up-key' },
  });
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(panel.getByLabelText('New value')).toHaveValue('');
});

test('AC17_aWrongCodeKeepsAskingAndChangesNothing', async () => {
  vi.mocked(updateKey).mockRejectedValueOnce(CODE_MISSING);
  vi.mocked(enterSecondFactor).mockRejectedValue({ code: 'CODE_WRONG', detail: 'Wrong code.' });
  const { panel } = await openPage();
  save(panel, 'made-up-key');
  await screen.findByRole('dialog');

  await enterCode('000000');

  expect(await screen.findByRole('alert')).toHaveTextContent('Wrong code.');
  expect(screen.getByRole('dialog')).toBeInTheDocument();
  expect(updateKey).toHaveBeenCalledTimes(1);
});

test('AC17_closingTheDialogChangesNothingAndKeepsWhatWasTyped', async () => {
  vi.mocked(updateKey).mockRejectedValueOnce(CODE_MISSING);
  const { panel } = await openPage();
  save(panel, 'made-up-key');
  await screen.findByRole('dialog');

  fireEvent.click(screen.getByRole('button', { name: 'Close' }));

  await waitFor(() => {
    expect(panel.getByLabelText('New value')).toHaveFocus();
  });
  expect(panel.getByLabelText('New value')).toHaveValue('made-up-key');
  expect(panel.getByRole('status')).not.toHaveTextContent('Saved.');
  expect(updateKey).toHaveBeenCalledTimes(1);
});

test('shows why a value was refused', async () => {
  vi.mocked(updateKey).mockRejectedValue({ code: 'EXTERNAL_SERVICE_KEY_INVALID', detail: 'No.' });
  const { panel } = await openPage();

  save(panel, 'made-up-key');

  expect(await panel.findByRole('alert')).toHaveTextContent('No.');
  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
});

test('says so when the keys cannot be loaded', async () => {
  vi.mocked(listKeyStatuses).mockRejectedValue({ code: 'INTERNAL_SERVER_ERROR' });
  render(
    <QueryClientProvider client={createQueryClient()}>
      <ExternalServiceKeysPage />
    </QueryClientProvider>,
  );

  expect(await screen.findByRole('alert')).toHaveTextContent('The keys could not be loaded.');
});
