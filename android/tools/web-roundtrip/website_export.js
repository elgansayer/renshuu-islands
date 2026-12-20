// Drives the real website (web/dist/index.html) in headless Chrome with synthetic activity only,
// then exports its backup with the site's own "Export backup" action.
//
//   node website_export.js OUT.json      (needs playwright-core and Google Chrome; see run.sh)
//
// Activity: a personal island made with the builder; N4 "Take the right train" line 6 saved as a
// favourite and recalled; two Meaning practice answers (results); playback started from line 6,
// so the bookmark is mid-island. Headless Chrome has no speech voices, so nothing is heard.
const { chromium } = require('playwright-core');
const SITE = 'file://' + require('path').resolve(__dirname, '../../../web/dist/index.html');
const OUT = process.argv[2];
const state = page => page.evaluate(() => JSON.parse(localStorage.getItem('renshuu-islands-v1') || '{}'));
const visible = (page, sel) => page.$$eval(sel, es => es.filter(e => e.offsetParent).map(e => e.dataset.id || e.dataset.grade || e.textContent.trim().slice(0, 30)));
(async () => {
  const browser = await chromium.launch({ channel: 'chrome', headless: true });
  const ctx = await browser.newContext({ acceptDownloads: true, viewport: { width: 1200, height: 900 } });
  const page = await ctx.newPage();
  page.on('pageerror', e => console.log('PAGEERROR', e.message));
  await page.goto(SITE);
  await page.waitForTimeout(2000);

  // 1. A personal island through the site's builder.
  await page.click('[data-action="course-build"]');
  await page.fill('#island-name', 'Synthetic commute');
  await page.selectOption('#island-level', 'N4');
  await page.fill('#island-source', 'I walk to the station. | えきまで あるきます。\nThe train is late. | でんしゃが おくれています。\nLet’s take the bus. | バスに のりましょう。');
  await page.click('button:has-text("Create island")');
  await page.waitForTimeout(1200);
  let s = await state(page);
  console.log('custom islands:', (s.customIslands || []).map(i => i.name), 'sentences:', (s.customSentences || []).length);

  // The site's Anki file and island pack of the new island (My islands), to compare with the app's.
  await page.click('[data-action="tab"][data-tab="islands"]');
  await page.waitForTimeout(600);
  await page.click('[data-action="hub"]:has-text("My islands")');
  await page.waitForTimeout(600);
  for (const action of ['export-anki', 'export-pack']) {
    const [file] = await Promise.all([page.waitForEvent('download'), page.click(`[data-action="${action}"]`)]);
    const filePath = require('path').join(require('path').dirname(OUT), 'website-' + file.suggestedFilename());
    await file.saveAs(filePath);
    console.log('island', action, file.suggestedFilename(), '->', filePath);
  }

  // 2. Open the course island N4 "Take the right train".
  const map = await page.$('[data-action="hub"]:has-text("Island map")');
  if (map && await map.isVisible()) { await map.click(); await page.waitForTimeout(600); }
  await page.click('[data-action="course-level"][data-id="N4"]');
  await page.waitForTimeout(600);
  await page.click('[data-action="course-open"]:has-text("Start island")');
  await page.waitForTimeout(1000);
  await page.click('[data-action="tab"][data-tab="recall"]');
  await page.waitForTimeout(800);
  // 3. Line 6: save it, recall it (reveal, grade Easy), then play from it so it is the bookmark.
  await page.click('[data-action="jump"][data-id="n4-rail-6"]');
  await page.waitForTimeout(600);
  await page.click('[data-action="tab"][data-tab="recall"]');
  await page.waitForTimeout(600);
  console.log('recall card:', await visible(page, '[data-action="favorite"]'));
  await page.click('[data-action="favorite"][data-id="n4-rail-6"]');
  await page.waitForTimeout(500);
  await page.click('[data-action="reveal"]');
  await page.waitForTimeout(500);
  await page.click('[data-action="grade"][data-grade="3"]');
  await page.waitForTimeout(800);
  // 4. Practice (Meaning): two answers, recorded by the site as results.
  await page.click('[data-action="tab"][data-tab="practice"]');
  await page.waitForTimeout(800);
  await page.click('[data-action="practice-mode"][data-mode="meaning"]');
  await page.waitForTimeout(800);
  for (let i = 0; i < 2; i++) {
    await page.waitForTimeout(1500);
    const answers = await page.locator('[data-action="answer"]:not([disabled])').all();
    let pick = answers[0];
    for (const b of answers) if (/Excuse me|Take this train/.test(await b.textContent())) { pick = b; break; }
    if (pick) { await pick.click(); await page.waitForTimeout(700); }
    const next = page.locator('[data-action="practice-next"]');
    if (await next.count() && await next.first().isVisible()) { await next.first().click(); await page.waitForTimeout(700); }
  }
  await page.waitForTimeout(1500);
  s = await state(page);
  console.log('favorites', s.favorites, '| records', Object.keys(s.progress.records || {}));
  // 5. Play from line 6, so it becomes the bookmark.
  await page.click('[data-action="jump"][data-id="n4-rail-6"]');
  await page.waitForTimeout(600);
  await page.click('[data-action="walk-start"][data-id="n4-rail-6"]');
  await page.waitForTimeout(2500);
  const stop = await page.$('[data-action="stop-audio"]');
  if (stop && await stop.isVisible()) await stop.click();
  await page.waitForTimeout(800);

  s = await state(page);
  console.log('walk.id:', s.walk && s.walk.id);

  // 6. Export with the site's own action (Settings drawer > Export backup).
  await page.click('[data-action="settings"]');
  await page.waitForTimeout(600);
  const [dl] = await Promise.all([page.waitForEvent('download'), page.click('[data-action="export-json"]')]);
  await dl.saveAs(OUT);
  console.log('exported', dl.suggestedFilename(), '->', OUT);
  await page.screenshot({ path: OUT.replace(/\.json$/, '-site.png') });
  await browser.close();
})();
