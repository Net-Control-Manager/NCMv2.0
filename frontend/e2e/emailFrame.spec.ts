import { expect, type Page, test } from '@playwright/test';

/** Everything an email could try. It must stay as it is, and nothing may leave the browser. */
const HOSTILE_EMAIL = `<!doctype html>
<html><head>
<title>Email</title>
<base href="https://evil.example/" target="_self">
<meta http-equiv="refresh" content="0;url=https://evil.example/refresh">
<link rel="stylesheet" href="https://evil.example/style.css">
<link rel="preconnect" href="https://evil.example">
<style>
  @import url('https://evil.example/import.css');
  @font-face { font-family: evil; src: url('https://evil.example/font.woff2'); }
  body { font-family: evil; background: url('https://evil.example/background.png'); }
</style>
<script src="https://evil.example/script.js"></script>
<script src="/assets/any.js"></script>
</head><body>
<p id="state">untouched</p>
<p id="styled" style="color: rgb(1, 2, 3)">styled</p>
<script>
  document.getElementById('state').textContent = 'script ran';
  top.location = 'https://evil.example/top';
</script>
<img src="https://evil.example/image.png" alt="">
<img src="x" alt="" onerror="document.getElementById('state').textContent = 'handler ran'">
<svg onload="document.getElementById('state').textContent = 'svg ran'"></svg>
<iframe src="https://evil.example/frame"></iframe>
<iframe srcdoc="<script>parent.document.getElementById('state').textContent = 'ran'</script>"></iframe>
<object data="https://evil.example/object"></object>
<video src="https://evil.example/video" autoplay></video>
<a href="https://evil.example/plain">plain</a>
<a href="https://evil.example/self" target="_self">self</a>
<a href="https://evil.example/top" target="_top">top</a>
<a href="https://evil.example/parent" target="_parent">parent</a>
<a href="https://evil.example/new" target="_blank">new</a>
<a href="https://localhost/admin/login" target="_top">portal</a>
<a href="javascript:document.getElementById('state').textContent = 'link ran'">javascript</a>
<form action="https://evil.example/form" method="post"><input name="a"><button>submit</button></form>
<form action="https://localhost/api/v1/session" method="post" target="_top"><button>logout</button></form>
</body></html>`;

/** As the portal does it, in a page with NCM's real rules. */
async function showEmail(page: Page, html: string) {
  await page.goto('/admin/login');
  await page.evaluate(async (email) => {
    const frame = document.createElement('iframe');
    frame.name = 'viewer';
    frame.setAttribute('sandbox', 'allow-scripts');
    frame.style.width = '600px';
    frame.style.height = '900px';
    frame.src = '/email-frame.html';
    const isLoaded = new Promise((resolve) => {
      frame.addEventListener('load', resolve);
    });
    document.body.prepend(frame);
    await isLoaded;
    frame.contentWindow?.postMessage(email, '*');
  }, html);
  return page.frameLocator('iframe[name=viewer]').frameLocator('iframe');
}

test('A27_AC27_anEmailCanRunLoadSendAndReachNothing', async ({ page, context }) => {
  const requests: string[] = [];
  await context.route(/evil\.example/, async (route) => {
    requests.push(route.request().url());
    await route.fulfill({ body: '' });
  });
  const email = await showEmail(page, HOSTILE_EMAIL);

  await expect(email.locator('#styled')).toHaveCSS('color', 'rgb(1, 2, 3)');
  for (const name of ['plain', 'self', 'top', 'parent', 'new', 'portal', 'javascript']) {
    await email.getByRole('link', { name, exact: true }).click();
  }
  await email.getByRole('button', { name: 'submit' }).click();
  await email.getByRole('button', { name: 'logout' }).click();
  // Time for a script, a redirect or a request to happen.
  await page.waitForTimeout(1500);

  await expect(email.locator('#state')).toHaveText('untouched');
  expect(requests).toEqual([]);
  expect(context.pages()).toHaveLength(1);
  await expect(page).toHaveURL('https://localhost/admin/login');
});

test('A27_AC27_theFrameHasNoAccessToThePortalAndOnlyThePortalCanFillIt', async ({ page }) => {
  await showEmail(page, '<p>email</p>');
  const viewer = page.frame('viewer');

  expect(await viewer?.evaluate(() => origin)).toBe('null');
  expect(
    await viewer?.evaluate(() => {
      try {
        return top?.document.title;
      } catch (error) {
        return (error as Error).name;
      }
    }),
  ).toBe('SecurityError');
  await viewer?.evaluate(() => {
    postMessage('<p>from elsewhere</p>', '*');
  });
  await expect(
    page.frameLocator('iframe[name=viewer]').frameLocator('iframe').getByText('email'),
  ).toBeVisible();
});

test('A27_AC27_theFramePageHasItsOwnStrictRules', async ({ request }) => {
  const headers = (await request.get('/email-frame.html')).headers();

  expect(headers['content-security-policy']).toMatch(
    /^default-src 'none'; script-src 'sha256-[^']+'; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'; frame-ancestors 'self'; sandbox allow-scripts$/,
  );
  expect(headers['x-content-type-options']).toBe('nosniff');
});
