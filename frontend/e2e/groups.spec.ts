import { expect, type Page, test } from '@playwright/test';
import { collectBrowserErrors } from './browserErrors';
import { expectToFitAPhone } from './fitsAPhone';

const LONG_NAME = 'Example County SKYWARN and Emergency Communications Volunteers';
const GROUP_ID = '0b0e7a52-94a2-4a55-9a4c-2f2f9a5f0b11';
const NET_TEMPLATE_ID = '1b0e7a52-94a2-4a55-9a4c-2f2f9a5f0b11';
const GROUP = { id: GROUP_ID, name: LONG_NAME, callsign: 'N0AAA' };
const INVITATION = {
  id: 'made-up',
  groupName: LONG_NAME,
  groupCallsign: 'N0AAA',
  expiresAt: '2031-05-05T05:05:05Z',
};

const madeUpText = (name: string) => ({
  id: 'made-up',
  name,
  text: '<h3>Good evening</h3><p>This is <strong>N0AAA</strong>.</p><ol><li><p>Emergencies</p></li></ol>',
  dateAdded: '2026-12-31T18:00:00Z',
  version: 0,
});

/** The page needs a login, so these answers are made up. `empty-stack` tests it with real ones. */
const ANSWERS = {
  session: {
    visitor: 'USER',
    owedStep: 'NONE',
    secondStepMethods: [],
    areEmailCodesBlocked: false,
  },
  account: { email: 'user@example.com', isDarkMode: false },
  'account/group-invitations': [INVITATION],
  groups: [GROUP],
  [`groups/${GROUP_ID}`]: {
    ...GROUP,
    groupType: 'Example type',
    groupTypeId: 'made-up',
    frequencies: ['146.520 MHz', '443.125 MHz', LONG_NAME].map((frequency, index) => ({
      id: `made-up-${index.toString()}`,
      bandId: 'made-up',
      bandName: '2 m',
      isBandRemoved: false,
      frequency,
      version: 0,
    })),
    version: 0,
    isDeleted: false,
  },
  [`groups/${GROUP_ID}/managers`]: [
    { id: 'me', isYou: true, callsign: 'N0AAA', firstName: 'ROBIN', lastName: 'EXAMPLE' },
    { id: 'other', isYou: false, email: `${'long.address.'.repeat(4)}of.someone@example.com` },
  ],
  [`groups/${GROUP_ID}/manager-invitations`]: [
    { id: 'made-up', email: 'invited@example.com', expiresAt: '2031-05-05T05:05:05Z' },
  ],
  [`groups/${GROUP_ID}/net-templates`]: [
    {
      id: NET_TEMPLATE_ID,
      name: LONG_NAME,
      defaultNetName: '{group}',
      netType: { id: 'made-up', name: 'Weekly', isRemoved: false },
      bands: [{ id: 'made-up', name: '2 m', isRemoved: false }],
      frequencies: [
        { band: { id: 'made-up', name: '2 m', isRemoved: false }, frequency: '146.520 MHz' },
      ],
      rollCallId: 'made-up',
      version: 0,
    },
  ],
  [`groups/${GROUP_ID}/roll-calls`]: [
    { id: 'made-up', name: 'Officers', callsigns: ['N0AAA', 'N0BBB', 'N0CCC'], version: 0 },
  ],
  [`groups/${GROUP_ID}/preambles`]: [madeUpText(LONG_NAME)],
  [`groups/${GROUP_ID}/closings`]: [madeUpText('Goodbye')],
  'net-types': [{ id: 'made-up', name: 'Weekly', isDefault: true }],
  'group-types': [{ id: 'made-up', name: 'Example type', isDefault: true }],
  bands: [{ id: 'made-up', name: '2 m', isDefault: true }],
};

test.beforeEach(async ({ page }) => {
  for (const [path, json] of Object.entries(ANSWERS)) {
    await page.route(`**/api/v1/${path}`, (route) => route.fulfill({ json }));
  }
  // Night mode is saved in the account, and the answer is the changed account.
  await page.route('**/api/v1/account/preferences', (route) =>
    route.fulfill({ json: { ...ANSWERS.account, ...(route.request().postDataJSON() as object) } }),
  );
});

const dialogOf = (page: Page) => page.getByRole('dialog', { name: 'Create a Group' });

test('A32_AC2_AC11_myGroupsFitsAPhoneInDayAndNightModeWithoutErrors', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.goto('/groups');
  await expect(page.getByRole('heading', { name: LONG_NAME })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Invitations' })).toBeVisible();

  await expectToFitAPhone(page);

  expect(errors).toEqual([]);
});

test('A32_AC3_theDialogOpensByItsAddressAndFitsAPhone', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.setViewportSize({ width: 320, height: 640 });
  await page.goto('/groups?create-group');
  await page.reload();
  const dialog = dialogOf(page);
  await dialog.getByRole('button', { name: 'Add Frequency' }).click();
  await dialog.getByRole('button', { name: 'Add Manager' }).click();
  await dialog.getByLabel('Website').fill('example.org');
  await dialog.getByRole('button', { name: 'Create Group' }).click();
  await expect(dialog.getByText('Enter the name of the Group.')).toBeVisible();

  for (const theme of ['day', 'night']) {
    await page.evaluate((mode) => {
      document.documentElement.setAttribute('data-theme', mode);
    }, theme);
    const tooWide = await dialog.evaluate(
      ({ scrollWidth, clientWidth }) => scrollWidth - clientWidth,
    );
    expect(tooWide, theme).toBeLessThanOrEqual(0);
  }
  expect(errors).toEqual([]);
});

test('A32_AC3_theDialogWorksByKeyboardAndAsksBeforeWhatWasTypedIsLost', async ({ page }) => {
  await page.goto('/groups');
  const button = page.getByRole('button', { name: 'Create New Group' });
  const question = page.getByRole('dialog', { name: 'Close without creating the Group?' });
  await button.focus();
  await page.keyboard.press('Enter');
  await expect(page).toHaveURL('/groups?create-group');
  await expect(dialogOf(page).getByLabel('Group name')).toBeFocused();
  await page.keyboard.type('Example');

  await page.goBack();
  await expect(question).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(question).toBeHidden();
  await expect(page).toHaveURL('/groups?create-group');
  await expect(dialogOf(page).getByLabel('Group name')).toHaveValue('Example');
  await expect(dialogOf(page).getByLabel('Group name')).toBeFocused();

  await page.keyboard.press('Escape');
  await question.getByRole('button', { name: 'Close without creating' }).press('Enter');
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page).toHaveURL('/groups');
  await expect(button).toBeFocused();
});

test('A33_AC1_eachSectionHasItsAddressAlsoAfterAReloadAndBackGoesToTheLastOne', async ({
  page,
}) => {
  const errors = collectBrowserErrors(page);
  await page.goto('/groups');
  await page.getByRole('link', { name: `Manage Group: ${LONG_NAME}` }).click();
  await expect(page).toHaveURL(`/groups/${GROUP_ID}`);
  await expect(page.getByRole('region', { name: 'Group Information' })).toBeVisible();
  const requests: string[] = [];
  page.on('request', (request) => requests.push(request.url()));

  for (const [section, title] of [
    ['managers', 'Group Managers'],
    ['templates', 'Net Templates'],
    ['preambles', 'Preambles & Closings'],
    ['pois', 'POIs'],
  ] as const) {
    await page.getByRole('link', { name: title }).click();
    await expect(page).toHaveURL(`/groups/${GROUP_ID}/${section}`);
    await expect(page.getByRole('region', { name: title })).toBeVisible();
  }
  expect(requests).toEqual([]);

  await page.reload();
  await expect(page.getByRole('region', { name: 'POIs' })).toBeVisible();
  await page.goBack();
  await expect(page.getByRole('region', { name: 'Preambles & Closings' })).toBeVisible();
  expect(errors).toEqual([]);
});

test('A33_AC2_AC3_theInformationFitsAPhoneInDayAndNightModeWithoutErrors', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.goto(`/groups/${GROUP_ID}`);
  await page.getByRole('button', { name: 'Edit 443.125 MHz (2 m)' }).click();
  await expect(page.getByLabel('Frequency', { exact: true })).toHaveValue('443.125 MHz');
  await expectToFitAPhone(page);

  await page.getByRole('button', { name: 'Cancel' }).click();
  await page.getByRole('button', { name: 'Change the order' }).click();
  await expectToFitAPhone(page);

  expect(errors).toEqual([]);
});

test('A33_AC2_AC3_whileSavingTypingChangesNothingAndTheFocusStays', async ({ page }) => {
  await page.goto(`/groups/${GROUP_ID}`);
  const information = Promise.withResolvers<undefined>();
  const frequency = Promise.withResolvers<undefined>();
  const details = { ...ANSWERS[`groups/${GROUP_ID}`], name: 'First' };
  await page.route(`**/api/v1/groups/${GROUP_ID}`, async (route) => {
    if (route.request().method() === 'PUT') await information.promise;
    await route.fulfill({ json: details });
  });
  await page.route('**/frequencies/made-up-1', async (route) => {
    await frequency.promise;
    await route.fulfill({ json: details });
  });

  const name = page.getByLabel('Group name');
  await name.fill('First');
  await name.press('Enter');
  await expect(name).not.toBeEditable();
  await page.keyboard.type(' and more');
  await expect(name).toBeFocused();
  await expect(name).toHaveValue('First');
  information.resolve(undefined);
  await expect(page.getByText('The information is saved.')).toBeVisible();
  await page.keyboard.type(' and more');
  await expect(name).toHaveValue('First and more');

  await page.getByRole('button', { name: 'Edit 443.125 MHz (2 m)' }).click();
  const text = page.getByLabel('Frequency', { exact: true });
  await text.fill('mine');
  await text.press('Enter');
  await expect(text).not.toBeEditable();
  const band = page.getByLabel('Band');
  await band.focus();
  await page.keyboard.press('Home');
  await expect(band).toBeFocused();
  await expect(band).toHaveValue('made-up');
  frequency.resolve(undefined);
  await expect(page.getByText('The frequency is saved.')).toBeVisible();
});

test('A33_AC3_theOrderChangesByKeyboardAndTheFocusStaysOnTheRow', async ({ page }) => {
  await page.goto(`/groups/${GROUP_ID}`);
  await page.getByRole('button', { name: 'Change the order' }).press('Enter');
  const down = page.getByRole('button', { name: 'Move down: 146.520 MHz (2 m)' });
  await expect(down).toBeFocused();

  await page.keyboard.press('Enter');
  await page.keyboard.press('Enter');
  await page.keyboard.press('Enter');

  await expect(page.getByText('Now at place 3 of 3.')).toBeVisible();
  await expect(down).toBeFocused();
  const rows = page.getByRole('region', { name: 'Group frequencies' }).getByRole('listitem');
  await expect(rows.last()).toContainText('146.520 MHz');
});

test('A33_AC3_pressingEnterTwiceRemovesNothing', async ({ page }) => {
  const requests: string[] = [];
  await page.goto(`/groups/${GROUP_ID}`);
  page.on('request', (request) => requests.push(request.method()));
  const remove = page.getByRole('button', { name: 'Remove 443.125 MHz (2 m)' });

  await remove.press('Enter');
  await expect(page.getByRole('button', { name: 'Keep 443.125 MHz (2 m)' })).toBeFocused();
  await page.keyboard.press('Enter');

  await expect(page.getByRole('button', { name: 'Edit 443.125 MHz (2 m)' })).toBeFocused();
  await expect(remove).toBeVisible();
  expect(requests).not.toContain('DELETE');
});

test('A33_AC4_theManagersFitAPhoneInDayAndNightModeWithoutErrors', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.goto(`/groups/${GROUP_ID}/managers`);
  await expect(page.getByText('invited@example.com')).toBeVisible();

  await expectToFitAPhone(page);

  await page.getByRole('button', { name: /^Withdraw/ }).click();
  await expect(page.getByRole('dialog', { name: 'Withdraw this invitation?' })).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(page.getByRole('button', { name: /^Withdraw/ })).toBeFocused();
  expect(errors).toEqual([]);
});

test('A34_AC1_theNetTemplatesAndRollCallsFitAPhoneInDayAndNightModeWithoutErrors', async ({
  page,
}) => {
  const errors = collectBrowserErrors(page);
  await page.goto(`/groups/${GROUP_ID}/templates`);
  const name = page.getByRole('button', { name: 'Officers', exact: true });
  await expect(page.getByRole('link', { name: LONG_NAME, exact: true })).toBeVisible();
  await expectToFitAPhone(page);

  await name.click();
  await expect(page.getByRole('dialog', { name: 'Edit Roll Call' })).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(name).toBeFocused();

  await page.getByRole('button', { name: 'Create New Roll Call' }).click();
  await expect(page).toHaveURL(`/groups/${GROUP_ID}/templates?new-roll-call`);
  await page.reload();
  await expect(page.getByRole('dialog', { name: 'Create a Roll Call' })).toBeVisible();
  await page.goBack();
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page.getByRole('region', { name: 'Net Templates' })).toBeVisible();
  expect(errors).toEqual([]);
});

test('A34_AC2_AC5_theEditorFitsAPhoneInDayAndNightModeWithoutErrors', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.goto(`/groups/${GROUP_ID}/templates`);
  await page.getByRole('link', { name: LONG_NAME, exact: true }).click();
  await expect(page).toHaveURL(`/groups/${GROUP_ID}/templates/${NET_TEMPLATE_ID}`);
  await expect(page.getByLabel('Primary frequency')).toHaveValue('146.520 MHz');
  const band = page.getByLabel('Net Bands (optional)');
  await band.fill('A Band with a name that is almost too long for it');
  await band.press('Enter');
  await band.fill('not added');
  await page.getByLabel('Default net name').fill('{time}');
  await page.getByRole('button', { name: 'Save Net Template' }).click();
  await expect(page.getByText(/^Press “Add”/)).toBeVisible();

  await expectToFitAPhone(page);

  expect(errors).toEqual([]);
});

test('A34_AC3_aVariableIsInsertedAtTheCursorAlsoByKeyboard', async ({ page }) => {
  await page.goto(`/groups/${GROUP_ID}/templates/${NET_TEMPLATE_ID}`);
  const field = page.getByLabel('Default net name');
  // Nobody was in the field yet, so it goes to the end.
  await page.getByRole('button', { name: 'Net date' }).click();
  await expect(field).toHaveValue('{group}{date}');
  await expect(field).toBeFocused();

  await page.keyboard.press('Home');
  await page.keyboard.type('Our ');
  await page.getByRole('button', { name: 'Net Type' }).focus();
  await page.keyboard.press('Enter');
  await page.keyboard.type(' of ');

  await expect(field).toHaveValue('Our {type} of {group}{date}');
});

test('A34_AC4_AC5_bandsAreChosenAndRemovedByKeyboard', async ({ page }) => {
  await page.goto(`/groups/${GROUP_ID}/templates/new`);
  const band = page.getByLabel('Net Bands (optional)');
  await band.focus();
  await page.keyboard.type('2 M');
  await page.keyboard.press('Enter');
  await page.keyboard.type('Own');
  await page.keyboard.press('Enter');
  await expect(band).toBeFocused();
  await expect(page.getByRole('group', { name: /^Frequency \d$/ })).toHaveCount(2);

  await page.keyboard.press('Shift+Tab');
  await expect(page.getByRole('button', { name: 'Remove Own' })).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(page.getByRole('button', { name: 'Remove 2 m' })).toBeFocused();
  await page.keyboard.press('Space');

  await expect(band).toBeFocused();
  await expect(page.getByRole('group', { name: /^Frequency \d$/ })).toHaveCount(0);
});

test('A34_AC2_AC6_backClosesTheRollCallAndThenAsksBeforeTheEditorIsLost', async ({ page }) => {
  await page.goto(`/groups/${GROUP_ID}/templates`);
  await page.getByRole('link', { name: 'Create New Net Template' }).click();
  const name = page.getByLabel('Net Template name');
  await name.fill('Typed');
  const button = page.getByRole('button', { name: 'Create New Roll Call' });
  await button.click();
  await expect(page.getByRole('dialog', { name: 'Create a Roll Call' })).toBeVisible();

  await page.goBack();
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(button).toBeFocused();
  await expect(name).toHaveValue('Typed');

  await page.goBack();
  const question = page.getByRole('dialog', { name: 'Leave without saving?' });
  await question.getByRole('button', { name: 'Keep editing' }).click();
  await expect(name).toHaveValue('Typed');
  await page.goBack();
  await question.getByRole('button', { name: 'Leave without saving' }).click();
  await expect(page).toHaveURL(`/groups/${GROUP_ID}/templates`);
});

test('A34_AC2_AC6_afterAReloadBackAsksBeforeATypedRollCallIsLost', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.goto(`/groups/${GROUP_ID}/templates/new`);
  await page.getByRole('button', { name: 'Create New Roll Call' }).click();
  await expect(page).toHaveURL(`/groups/${GROUP_ID}/templates/new?new-roll-call`);
  await page.reload();
  const name = page.getByLabel('Roll Call name');
  await name.fill('Typed');

  await page.goBack();
  const question = page.getByRole('dialog', { name: 'Close without saving the Roll Call?' });
  await question.getByRole('button', { name: 'Keep editing' }).click();
  await expect(name).toHaveValue('Typed');
  await expect(page).toHaveURL(`/groups/${GROUP_ID}/templates/new?new-roll-call`);

  await page.goBack();
  await question.getByRole('button', { name: 'Close without saving' }).click();
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page).toHaveURL(`/groups/${GROUP_ID}/templates/new`);
  expect(errors).toEqual([]);
});

test('A34_AC2_backClosesTheDialogOfARollCallAndOnlyThenLeavesTheSection', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.goto(`/groups/${GROUP_ID}`);
  await page.getByRole('link', { name: 'Net Templates' }).click();
  const button = page.getByRole('button', { name: 'Edit Officers' });
  const dialog = page.getByRole('dialog', { name: 'Edit Roll Call' });
  await button.click();
  await expect(dialog).toBeVisible();

  await page.goBack();
  await expect(dialog).toBeHidden();
  await expect(button).toBeFocused();
  await expect(page).toHaveURL(`/groups/${GROUP_ID}/templates`);

  await button.click();
  await page.getByLabel('Roll Call name').fill('Typed');
  await page.goBack();
  const question = page.getByRole('dialog', { name: 'Close without saving the Roll Call?' });
  await question.getByRole('button', { name: 'Close without saving' }).click();
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page).toHaveURL(`/groups/${GROUP_ID}/templates`);

  await page.goBack();
  await expect(page).toHaveURL(`/groups/${GROUP_ID}`);
  expect(errors).toEqual([]);
});

/** As Word and web pages put it on the clipboard: with styles, a picture and a link. */
const COPIED_FROM_WORD =
  '<html xmlns:o="urn:schemas-microsoft-com:office:office"><head><style>p.MsoNormal{color:red}</style></head>' +
  '<body lang=EN-US style="tab-interval:.5in"><!--StartFragment--><p class=MsoNormal style="margin:0in;color:red">' +
  '<b style="mso-bidi-font-weight:normal"><span style="font-size:14pt">Welcome</span></b> to <a ' +
  'href="https://example.org" style="color:blue">the net</a><o:p></o:p></p><img src="https://example.org/x.png" ' +
  'style="width:10px" onerror="alert(1)"><script>alert(1)</script><!--EndFragment--></body></html>';

async function openNewPreamble(page: Page) {
  await page.goto(`/groups/${GROUP_ID}/preambles?new-preamble`);
  const dialog = page.getByRole('dialog', { name: 'Create a Preamble' });
  return { dialog, text: dialog.getByRole('textbox', { name: 'Text' }) };
}

test('A35_AC1_AC2_preamblesAndClosingsFitAPhoneInDayAndNightModeWithoutErrors', async ({
  page,
}) => {
  const errors = collectBrowserErrors(page);
  await page.goto(`/groups/${GROUP_ID}/preambles`);
  const name = page.getByRole('button', { name: LONG_NAME, exact: true });
  await expect(name).toBeVisible();
  await expectToFitAPhone(page);

  await page.setViewportSize({ width: 320, height: 640 });
  await name.click();
  const dialog = page.getByRole('dialog', { name: 'Edit Preamble' });
  await expect(dialog.getByRole('textbox', { name: 'Text' })).toContainText('Good evening');
  await expect(dialog.getByRole('button', { name: 'Subheading' })).toBeVisible();
  const overflow = await dialog.evaluate(
    ({ scrollWidth, clientWidth }) => scrollWidth - clientWidth,
  );
  expect(overflow).toBe(0);
  await page.keyboard.press('Escape');
  await expect(name).toBeFocused();

  await page.getByRole('button', { name: 'Create New Closing' }).click();
  await expect(page).toHaveURL(`/groups/${GROUP_ID}/preambles?new-closing`);
  await page.reload();
  await expect(page.getByRole('dialog', { name: 'Create a Closing' })).toBeVisible();
  await page.goBack();
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page.getByRole('region', { name: 'Preambles & Closings' })).toBeVisible();
  expect(errors).toEqual([]);
});

test('A35_AC3_theEditorWorksByKeyboardAndTabLeadsThroughIt', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  const { dialog, text } = await openNewPreamble(page);
  await expect(text).toBeVisible();
  const button = (name: string) => dialog.getByRole('button', { name, exact: true });

  await dialog.getByLabel('Name').focus();
  await page.keyboard.press('Tab');
  await expect(button('Bold')).toBeFocused();
  await page.keyboard.press('Space');
  await expect(text).toBeFocused();
  await expect(button('Bold')).toHaveAttribute('aria-pressed', 'true');
  await page.keyboard.type('Good');
  await page.keyboard.press('Control+b');
  await expect(button('Bold')).toHaveAttribute('aria-pressed', 'false');
  await page.keyboard.type(' evening');
  await page.keyboard.press('Enter');
  await page.keyboard.type('- one');
  await expect(button('Bulleted list')).toHaveAttribute('aria-pressed', 'true');
  await expect(text.locator('strong')).toHaveText('Good');
  await expect(text.getByRole('listitem')).toHaveText('one');

  await page.keyboard.press('Tab');
  await expect(text).not.toBeFocused();
  await expect(text).toContainText('one');
  await page.keyboard.press('Shift+Tab');
  await expect(text).toBeFocused();
  await page.keyboard.press('Shift+Tab');
  await expect(button('Subheading')).toBeFocused();
  expect(errors).toEqual([]);
});

test('A35_AC3_AC5_aTextCopiedFromWordLosesItsStylesAndTheBrowserBlocksNothing', async ({
  page,
}) => {
  const errors = collectBrowserErrors(page);
  const outside: string[] = [];
  page.on('request', (request) => {
    if (request.url().includes('example.org')) outside.push(request.url());
  });
  const { text } = await openNewPreamble(page);
  await text.focus();

  await text.evaluate((element, html) => {
    const clipboardData = new DataTransfer();
    clipboardData.setData('text/html', html);
    clipboardData.setData('text/plain', 'not used');
    element.dispatchEvent(
      new ClipboardEvent('paste', { clipboardData, bubbles: true, cancelable: true }),
    );
  }, COPIED_FROM_WORD);

  await expect(text).toHaveText('Welcome to the net');
  await expect(text.locator('strong')).toHaveText('Welcome');
  await expect(text.locator('a, img, span, script, [style]')).toHaveCount(0);
  await expect(page.locator('style')).toHaveCount(0);
  expect(outside).toEqual([]);
  expect(errors).toEqual([]);
});

/** Browsers read these too, though no program is known to write them. */
const RARE_HTML =
  '<base href="https://example.org/"><p/style="color:red">one</p><p title="x"style="color:red">two</p>' +
  '</template><base href="https://example.org/"><svg><style>p{color:red}</style></svg>' +
  '<template><p style="color:red">three</p></template><p style="font-weight:bold">four</p>';

for (const type of ['paste', 'drop'] as const) {
  test(`A35_AC5_rareFormsOfHtmlCauseNoReportsAfterA_${type}`, async ({ page }) => {
    const errors = collectBrowserErrors(page);
    const { text } = await openNewPreamble(page);
    await text.focus();

    await text.evaluate(
      (element, [eventType, html]) => {
        const content = new DataTransfer();
        content.setData('text/html', html);
        const { x, y } = element.getBoundingClientRect();
        const options = { bubbles: true, cancelable: true };
        element.dispatchEvent(
          eventType === 'paste'
            ? new ClipboardEvent('paste', { ...options, clipboardData: content })
            : new DragEvent('drop', {
                ...options,
                dataTransfer: content,
                clientX: x + 20,
                clientY: y + 20,
              }),
        );
      },
      [type, RARE_HTML] as const,
    );

    await expect(text).toContainText('one');
    await expect(text.locator('strong')).toHaveText('four');
    expect(errors).toEqual([]);
  });
}

test('A35_AC5_pastingAScreenshotChangesNothingAndTheBrowserBlocksNothing', async ({
  page,
  context,
}) => {
  await context.grantPermissions(['clipboard-read', 'clipboard-write']);
  const errors = collectBrowserErrors(page);
  const { text } = await openNewPreamble(page);
  await text.focus();
  await page.keyboard.type('typed');
  await page.evaluate(async () => {
    const canvas = new OffscreenCanvas(20, 20);
    canvas.getContext('2d')?.fillRect(0, 0, 9, 9);
    const picture = await canvas.convertToBlob();
    await navigator.clipboard.write([new ClipboardItem({ 'image/png': picture })]);
  });

  await page.keyboard.press('Control+v');
  await page.keyboard.type(' on');

  await expect(text).toHaveText('typed on');
  // The browser would paste into a hidden box for 50 ms, and report the picture then.
  await page.waitForTimeout(200);
  expect(errors).toEqual([]);
});
