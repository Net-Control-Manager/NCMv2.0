import { expect, type Page, test } from '@playwright/test';

const TILE_SERVER = 'https://tile.openstreetmap.org/';
/** One transparent pixel. */
const TILE = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==',
  'base64',
);

const STATION = {
  id: '7',
  callsign: 'N0CALL',
  kind: 'HAM',
  status: 'ACTIVE',
  isLocationMissing: false,
  isClaimed: false,
  version: 0,
};

/** The real page under nginx's real headers, with made-up answers of the API and the map server. */
async function openStations(page: Page, location: object) {
  const answers: Record<string, object> = {
    '/api/v1/session': {
      visitor: 'ADMIN',
      owedStep: 'NONE',
      secondStepMethods: [],
      areEmailCodesBlocked: false,
    },
    '/api/v1/admin/stations/search': {
      content: [STATION],
      page: { number: 0, size: 20, totalElements: 1, totalPages: 1 },
    },
    '/api/v1/admin/stations/7/location': {
      isLocationTyped: false,
      mapTileUrl: `${TILE_SERVER}{z}/{x}/{y}.png`,
      ...location,
    },
  };
  await page.route('**/api/v1/**', async (route) => {
    const answer = answers[new URL(route.request().url()).pathname];
    await route.fulfill(answer ? { json: answer } : { status: 404, json: {} });
  });
  const tiles: { url: string; referer?: string }[] = [];
  await page.route(`${TILE_SERVER}**`, async (route) => {
    const headers = await route.request().allHeaders();
    tiles.push({ url: route.request().url(), referer: headers.referer });
    await route.fulfill({ contentType: 'image/png', body: TILE });
  });
  await page.goto('/admin/stations');
  await expect(page.getByRole('cell', { name: 'N0CALL', exact: true })).toBeVisible();
  return tiles;
}

test('A27_AC17_theMapWorksUnderNcmsHeadersAndLoadsOnlyWhenOpened', async ({ page }) => {
  const problems: string[] = [];
  page.on('console', (message) => {
    // The other endpoints of the page answer 404 here.
    if (message.type() === 'error' && !message.text().includes('404')) {
      problems.push(message.text());
    }
  });
  const scripts: string[] = [];
  page.on('request', (request) => scripts.push(request.url()));
  const tiles = await openStations(page, { latitude: 38.9142, longitude: -94.3781 });
  expect(tiles).toEqual([]);
  expect(scripts.filter((url) => url.includes('LocationMap'))).toEqual([]);

  await page.getByRole('button', { name: 'Location of N0CALL' }).click();
  const dialog = page.getByRole('dialog', { name: 'Location of N0CALL' });

  await expect(dialog.getByText('38.91420, -94.37810')).toBeVisible();
  const marker = dialog.getByAltText('N0CALL');
  await expect(marker).toBeVisible();
  expect(await marker.evaluate((image: HTMLImageElement) => image.naturalWidth)).toBeGreaterThan(0);
  await expect(dialog.getByRole('link', { name: 'OpenStreetMap contributors' })).toBeVisible();
  await expect(dialog.locator('.leaflet-tile-loaded').first()).toBeAttached();
  expect(tiles.length).toBeGreaterThan(0);
  // Only NCM's domain, never the page.
  expect(new Set(tiles.map(({ referer }) => referer))).toEqual(new Set(['https://localhost/']));
  expect(problems).toEqual([]);
});

test('A27_AC17_withoutALocationThereIsNoMap', async ({ page }) => {
  const tiles = await openStations(page, {});

  await page.getByRole('button', { name: 'Location of N0CALL' }).click();

  await expect(page.getByText('This Station has no location, so there is no map.')).toBeVisible();
  expect(tiles).toEqual([]);
});

test('A27_AC17_onlyTheMapServerIsAddedToTheAllowedImages', async ({ request }) => {
  const page = await request.get('/');
  const policy = page.headers()['content-security-policy'];

  expect(policy).toBe(
    "default-src 'self'; img-src 'self' https://tile.openstreetmap.org; object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'",
  );
  expect(page.headers()['referrer-policy']).toBe('same-origin');
});
