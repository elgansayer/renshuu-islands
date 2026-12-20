// Imports a backup into the real website (web/dist/index.html) with the site's own Import action,
// in a fresh headless Chrome profile, then prints what the site stored and shows.
//
//   node website_import.js BACKUP.json SCREENSHOT.png [ORIGINAL_WEBSITE_EXPORT.json]
//
// With the third argument, the restored state is compared field by field with the website's own
// earlier export (PASS/FAIL lines; exit code 1 on any difference).
const { chromium } = require('playwright-core');
const SITE = 'file://' + require('path').resolve(__dirname, '../../../web/dist/index.html');
const FILE = process.argv[2], SHOT = process.argv[3];
(async () => {
  const browser = await chromium.launch({ channel: 'chrome', headless: true });
  const page = await (await browser.newContext({ viewport: { width: 1200, height: 900 } })).newPage();
  page.on('pageerror', e => console.log('PAGEERROR', e.message));
  page.on('dialog', d => { console.log('DIALOG', d.message().slice(0, 200)); d.accept(); });
  await page.goto(SITE);
  await page.waitForTimeout(2000);
  await page.click('[data-action="settings"]');
  await page.waitForTimeout(600);
  const [chooser] = await Promise.all([page.waitForEvent('filechooser'), page.click('[data-action="import-json"]')]);
  await chooser.setFiles(FILE);
  await page.waitForTimeout(2500);
  const toast = await page.$$eval('.toast, [role=status]', es => es.map(e => e.textContent.trim()).filter(Boolean));
  console.log('site messages:', toast);
  const s = await page.evaluate(() => JSON.parse(localStorage.getItem('renshuu-islands-v1') || '{}'));
  console.log('custom islands:', (s.customIslands || []).map(i => i.name), '| sentences:', (s.customSentences || []).length);
  console.log('favorites:', s.favorites, '| walk.id:', s.walk && s.walk.id, '| speaking:', JSON.stringify(s.speaking));
  console.log('records:', JSON.stringify((s.progress || {}).records));
  // Compare with the website's original export (third argument), field by field.
  if (process.argv[4]) {
    const orig = JSON.parse(require('fs').readFileSync(process.argv[4], 'utf8').replace(/^\uFEFF/, ''));
    let fails = 0;
    const same = (what, a, b) => { const ok = JSON.stringify(a) === JSON.stringify(b); if (!ok) fails++; console.log((ok ? 'PASS ' : 'FAIL ') + what + (ok ? '' : `: ${JSON.stringify(a)} vs ${JSON.stringify(b)}`)); };
    same('round trip keeps personal islands', (s.customIslands || []).map(i => [i.id, i.name, i.level]), orig.customIslands.map(i => [i.id, i.name, i.level]));
    same('round trip keeps personal sentences', (s.customSentences || []).map(x => [x.id, x.english]), orig.customSentences.map(x => [x.id, x.english]));
    same('round trip keeps favourites', s.favorites, orig.favorites);
    same('round trip keeps the bookmark', s.walk.id, orig.walk.id);
    same('round trip keeps speaking scores', s.speaking, orig.speaking);
    for (const [id, r] of Object.entries(orig.progress.records)) {
      const back = (s.progress.records || {})[id] || {};
      same(`round trip keeps result ${id}`, [back.attempts, back.correct], [r.attempts, r.correct]);
    }
    process.exitCode = fails ? 1 : 0;
  }
  await page.click('[data-action="close-overlay"]').catch(() => {});
  await page.click('[data-action="tab"][data-tab="islands"]').catch(() => {});
  await page.waitForTimeout(1000);
  const resume = await page.$$eval('[data-action="walk-start"]', es => es.filter(e => e.offsetParent).map(e => e.getAttribute('aria-label')).slice(0, 2));
  console.log('site resume buttons:', resume);
  await page.screenshot({ path: SHOT });
  await browser.close();
})();
