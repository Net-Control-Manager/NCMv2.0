import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router';
import { beforeEach, expect, test, vi } from 'vitest';
import {
  type EmailTemplateResponse,
  getEmailLayout,
  getEmailTemplate,
  previewEmailLayout,
  previewEmailTemplate,
  searchEmailTemplates,
  updateEmailLayout,
  updateEmailTemplate,
} from '../../../api';
import { press } from '../../../testing/form';
import { answer, visitorIs } from '../../../testing/mockedApi';
import { pageOf } from '../../../testing/pages';
import { renderWithQueryClient } from '../../../testing/renderWithQueryClient';
import { EmailLayoutPage } from './EmailLayoutPage';
import { EmailTemplatePage } from './EmailTemplatePage';
import { EmailTemplatesPage } from './EmailTemplatesPage';

vi.mock('../../../api');

const LIST = '/admin/config/emails';
const TEMPLATE: EmailTemplateResponse = {
  templateKey: 'password-reset',
  description: 'Sent to reset a password.',
  subjectTemplate: 'Reset',
  htmlTemplate: '<p>{{link}}</p>',
  textTemplate: '{{link}}',
  placeholders: ['{{link}}'],
  version: 3,
  updatedAt: '2026-12-29T18:00:00Z',
};
const DRAFT = {
  subjectTemplate: 'Reset',
  htmlTemplate: '<b>{{link}}</b>',
  textTemplate: '{{link}}',
  version: 3,
};

function open(path: string) {
  const router = createMemoryRouter(
    [
      { path: LIST, element: <EmailTemplatesPage /> },
      { path: `${LIST}/layout`, element: <EmailLayoutPage /> },
      { path: `${LIST}/:templateKey`, element: <EmailTemplatePage /> },
    ],
    { initialEntries: [path] },
  );
  renderWithQueryClient(<RouterProvider router={router} />);
  return router;
}

async function changeHtml(value: string) {
  fireEvent.change(await screen.findByLabelText('HTML'), { target: { value } });
}

beforeEach(() => {
  vi.resetAllMocks();
  visitorIs('ADMIN');
  vi.mocked(searchEmailTemplates).mockResolvedValue(answer(pageOf([TEMPLATE])));
  vi.mocked(getEmailTemplate).mockResolvedValue(answer(TEMPLATE));
  vi.mocked(previewEmailTemplate).mockResolvedValue(
    answer({ subject: 'Reset', htmlBody: '<p>rendered</p>', textBody: 'rendered text' }),
  );
  vi.mocked(updateEmailTemplate).mockResolvedValue(answer({ ...TEMPLATE, ...DRAFT, version: 4 }));
});

test('AC25_anAdminChoosesATemplateFromTheList', async () => {
  open(LIST);
  const row = within(await screen.findByRole('row', { name: /password-reset/ }));

  fireEvent.click(row.getByRole('link', { name: 'Edit' }));

  expect(
    await screen.findByRole('heading', { name: 'Email template: password-reset' }),
  ).toBeInTheDocument();
  expect(await screen.findByText('Values you can use: {{link}}')).toBeInTheDocument();
});

test('AC25_theDraftIsRenderedBesideTheTextWhileTyping', async () => {
  open(`${LIST}/password-reset`);
  expect(await screen.findByText('rendered text')).toBeInTheDocument();

  await changeHtml(DRAFT.htmlTemplate);

  await waitFor(() => {
    expect(previewEmailTemplate).toHaveBeenLastCalledWith({
      path: { templateKey: 'password-reset' },
      body: DRAFT,
    });
  });
  expect(updateEmailTemplate).not.toHaveBeenCalled();
});

test('AC26_aMistakeIsExplainedWhileTypingAndWhenSaving', async () => {
  open(`${LIST}/password-reset`);
  await screen.findByText('rendered text');
  const refusal = { code: 'EMAIL_TEMPLATE_VALUE_MISSING', detail: 'There is no value "lnk".' };
  vi.mocked(previewEmailTemplate).mockRejectedValue(refusal);
  vi.mocked(updateEmailTemplate).mockRejectedValue(refusal);

  await changeHtml('{{lnk}}');
  expect(await screen.findByText(refusal.detail)).toBeInTheDocument();
  press(/Save/);

  await waitFor(() => {
    expect(screen.getAllByText(refusal.detail)).toHaveLength(2);
  });
  expect(screen.getByLabelText('HTML')).toHaveValue('{{lnk}}');
});

test('AC26_eachSaveIsBasedOnTheVersionThatTheTextCameFrom', async () => {
  open(`${LIST}/password-reset`);

  await changeHtml(DRAFT.htmlTemplate);
  press(/Save/);
  expect(await screen.findByText('Saved.')).toBeInTheDocument();
  expect(updateEmailTemplate).toHaveBeenLastCalledWith(expect.objectContaining({ body: DRAFT }));

  await changeHtml('{{link}}');
  expect(screen.queryByText('Saved.')).not.toBeInTheDocument();
  press(/Save/);
  await waitFor(() => {
    expect(updateEmailTemplate).toHaveBeenLastCalledWith(
      expect.objectContaining({ body: { ...DRAFT, htmlTemplate: '{{link}}', version: 4 } }),
    );
  });
});

test('AC25_leavingAsksFirstOnlyIfChangesWouldBeLost', async () => {
  const router = open(`${LIST}/password-reset`);
  await changeHtml(DRAFT.htmlTemplate);
  expect(fireEvent(window, new Event('beforeunload', { cancelable: true }))).toBe(false);

  fireEvent.click(screen.getByRole('link', { name: 'All templates' }));
  fireEvent.click(await screen.findByRole('button', { name: 'Keep editing' }));
  expect(router.state.location.pathname).toBe(`${LIST}/password-reset`);
  expect(screen.getByLabelText('HTML')).toHaveValue(DRAFT.htmlTemplate);

  press(/Save/);
  await screen.findByText('Saved.');
  expect(fireEvent(window, new Event('beforeunload', { cancelable: true }))).toBe(true);
  fireEvent.click(screen.getByRole('link', { name: 'All templates' }));
  await waitFor(() => {
    expect(router.state.location.pathname).toBe(LIST);
  });
});

test('AC25_theLayoutIsEditedTheSameWay', async () => {
  const layout = { htmlLayout: '{{{body}}}', textLayout: '{{{body}}}', version: 1 };
  const updatedAt = TEMPLATE.updatedAt;
  vi.mocked(getEmailLayout).mockResolvedValue(answer({ ...layout, updatedAt }));
  vi.mocked(previewEmailLayout).mockResolvedValue(
    answer({ subject: 'Subject', htmlBody: '<p>layout</p>', textBody: 'layout text' }),
  );
  vi.mocked(updateEmailLayout).mockResolvedValue(answer({ ...layout, updatedAt, version: 2 }));
  open(LIST);

  fireEvent.click(await screen.findByRole('link', { name: 'Edit the layout of all emails' }));
  expect(await screen.findByText('layout text')).toBeInTheDocument();
  const htmlLayout = '<div>{{{body}}}</div>';
  await changeHtml(htmlLayout);
  press(/Save/);

  await waitFor(() => {
    expect(updateEmailLayout).toHaveBeenCalledWith({ body: { ...layout, htmlLayout } });
  });
});
