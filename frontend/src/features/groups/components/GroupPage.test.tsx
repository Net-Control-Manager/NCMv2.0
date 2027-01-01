import { fireEvent, screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import { getGroup } from '../../../api';
import { press } from '../../../testing/form';
import { GROUP_ID, madeUpGroup } from '../../../testing/madeUpGroup';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { GroupPage } from './GroupPage';

vi.mock('../../../api');

const PAGE = `/groups/${GROUP_ID}`;
const SECTIONS = [
  ['', 'Group Information'],
  ['/managers', 'Group Managers'],
  ['/templates', 'Net Templates'],
  ['/preambles', 'Preambles & Closings'],
  ['/pois', 'POIs'],
] as const;

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('USER');
  vi.mocked(getGroup).mockResolvedValue(answer(madeUpGroup()));
});

function open(path: string) {
  const router = createMemoryRouter(
    [{ path: '/groups/:groupId/:section?', element: <GroupPage /> }],
    { initialEntries: [path] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

test.each(SECTIONS)('A33_AC1_theAddressWithTheEnd"%s"Opens"%s"', async (end, title) => {
  open(PAGE + end);

  expect(
    await screen.findByRole('heading', { level: 1, name: 'Example Radio Club' }),
  ).toBeInTheDocument();
  expect(screen.getByRole('region', { name: title })).toBeInTheDocument();
  expect(screen.getAllByRole('region', { name: /^(Group|Net|Pre|POI)/ })).toHaveLength(1);
  expect(screen.getByRole('link', { name: title })).toHaveAttribute('aria-current', 'true');
});

test('A33_AC1_changingTheSectionKeepsThePageAndLoadsNothing', async () => {
  const router = open(PAGE);
  const title = await screen.findByRole('heading', { name: 'Example Radio Club' });

  for (const [end, name] of SECTIONS) {
    fireEvent.click(screen.getByRole('link', { name }));
    expect(await screen.findByRole('region', { name })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe(PAGE + end);
  }

  expect(title).toBeInTheDocument();
  expect(getGroup).toHaveBeenCalledTimes(1);
});

test.each([`${PAGE}/nowhere`, `${PAGE}/information`, '/groups/nowhere'])(
  'A33_AC8_%sIsNotFoundAndAsksNothing',
  async (path) => {
    open(path);

    expect(
      await screen.findByRole('heading', { level: 1, name: "This page doesn't exist" }),
    ).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Go to the home page' })).toHaveAttribute('href', '/');
    expect(getGroup).not.toHaveBeenCalled();
  },
);

test.each(SECTIONS)('A33_AC8_aGroupOfOthersIsNotFoundAt"%s"', async (end) => {
  vi.mocked(getGroup).mockRejectedValue({ code: 'NOT_FOUND', detail: "This Group doesn't exist." });
  open(PAGE + end);

  expect(
    await screen.findByRole('heading', { level: 1, name: "This page doesn't exist" }),
  ).toBeInTheDocument();
});

test('A33_AC1_ifTheGroupCannotBeLoadedItCanBeTriedAgain', async () => {
  vi.mocked(getGroup).mockRejectedValueOnce(new Error('offline'));
  open(PAGE);
  expect(await screen.findByRole('alert')).toHaveTextContent('NCM could not be reached.');

  press('Try again');

  expect(await screen.findByRole('heading', { name: 'Example Radio Club' })).toBeInTheDocument();
});
