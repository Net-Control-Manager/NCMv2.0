import { act, fireEvent, screen, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { getSystemInfo } from '../../../api';
import { fill, press } from '../../../testing/form';
import { answer } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { NetConsolePage } from './NetConsolePage';

vi.mock('../../../api');

const DIALOGS = [
  ['Edit', '?edit', 'Edit Net'],
  ['Announce', '?announce', 'Create an Announcement'],
  ['Operators', '?operators', 'Net Operators'],
  ['Reports', '?reports', 'ICS Reports'],
  ['Close', '?close', 'Close This Net?'],
] as const;

beforeEach(() => {
  vi.mocked(getSystemInfo).mockResolvedValue(answer({ name: 'NCM', version: '1.2.3' }));
});

function openNet(rest: string) {
  const router = createMemoryRouter([{ path: '/nets/sample', element: <NetConsolePage /> }], {
    initialEntries: [`/nets/sample${rest}`],
  });
  renderWithQueryClient(<RouterProvider router={router} />);
  return () => router.createHref(router.state.location).replace('/nets/sample', '');
}

test.each(DIALOGS)(
  'AC9_theButton %s opens its dialog with an address',
  async (name, search, title) => {
    const address = openNet('#timeline');

    press(name);
    expect(screen.getByRole('dialog', { name: title })).toBeInTheDocument();
    expect(address()).toBe(`${search}#timeline`);

    await act(async () => {
      fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' });
      await Promise.resolve();
    });
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(address()).toBe('#timeline');
    expect(screen.getByRole('heading', { name: 'Net Timeline' })).toBeVisible();
  },
);

test.each(DIALOGS)('AC9_theDialogOf %s opens directly by address', (_name, search, title) => {
  const address = openNet(`${search}#timeline`);
  const dialog = within(screen.getByRole('dialog', { name: title }));

  fireEvent.click(dialog.getAllByRole('button', { name: /^(Close|Cancel)$/ })[0] as HTMLElement);

  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  expect(address()).toBe('#timeline');
});

test('AC9_ofSeveralDialogsInTheAddressOnlyTheFirstOpens', () => {
  openNet('?compact&reports&edit&close');

  expect(screen.getAllByRole('dialog')).toHaveLength(1);
  expect(screen.getByRole('dialog')).toHaveAccessibleName('ICS Reports');
});

test('AC9_theNetOperatorsAreShownButCannotBeChanged', () => {
  openNet('?operators');
  const dialog = screen.getByRole('dialog', { name: 'Net Operators' });
  expect(dialog).toHaveAccessibleDescription(/permissions can't be changed/);

  for (const [title, choices] of [
    ['Privileged Role Operators', ['Full Control', 'Full Control', 'Full Control']],
    ['Other Net Roles', ['View Only', 'View Only']],
    ['Additional Net Operators', ['Edit Net Details']],
  ] as const) {
    const group = within(screen.getByRole('region', { name: title }));
    const permissions = group.getAllByRole('combobox');
    expect(permissions).toHaveLength(choices.length);
    permissions.forEach((permission, index) => {
      expect(permission).toBeDisabled();
      expect(permission).toHaveDisplayValue(choices[index] as string);
    });
  }
  expect(screen.getByRole('button', { name: 'Add Operator' })).toBeDisabled();
});

test('AC12_closeNetStaysDisabledInTheSampleAndSaysWhy', async () => {
  openNet('?close');
  const closeNet = screen.getByRole('button', { name: 'CLOSE NET' });
  expect(closeNet).toBeDisabled();
  expect(closeNet).toHaveAccessibleDescription('CLOSE NET needs your callsign.');

  await fill('Type your callsign to confirm you want to close this net.', 'N0BBB');
  expect(closeNet).toHaveAccessibleDescription('CLOSE NET needs your callsign.');

  await fill('Type your callsign to confirm you want to close this net.', ' n0aaa ');
  expect(screen.getByRole('status')).toHaveTextContent(/this net is made up and can’t be closed/);
  expect(closeNet).toHaveAccessibleDescription(/can’t be closed/);
  expect(closeNet).toBeDisabled();
});
