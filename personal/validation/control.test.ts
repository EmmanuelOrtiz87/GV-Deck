import { test } from 'node:test';
import assert from 'node:assert/strict';
import { chromium, webkit } from 'playwright';
import { parsePair, startPanel } from '../portable/control.ts';
test('Solo QR nuevos de una red local con huella', () => {
  const qr =
    'GVD2|https://192.168.1.4:8294|' +
    (Math.floor(Date.now() / 1000) + 60) +
    '|123456|' +
    'A'.repeat(43) +
    '=';
  assert.equal(parsePair(qr).host, '192.168.1.4');
  for (const bad of [
    qr.replace('192.168.1.4', '8.8.8.8'),
    qr.replace('GVD2', 'GVUSB'),
    qr.slice(0, -1),
    qr + '|',
    qr.replace(/\d{10}/, '0000000000'),
  ])
    assert.throws(() => parsePair(bad));
});
for (const engine of [chromium, webkit])
  test('Mezclador local · ' + engine.name(), async () => {
    const calls: string[] = [];
    const key = 'A'.repeat(64);
    const panel = await startPanel(async (_, body) => {
      calls.push(body.action || 'live');
      if (!body.action) return { volume: 42, cpu: 11, ram: 19 };
      if (body.action === 'mixer') return { sessions: [{ name: 'Editor <b>', key, volume: 50 }] };
      return { success: true };
    }, 60000);
    const browser = await engine.launch(
      engine === webkit && process.env.GV_WEBKIT ? { executablePath: process.env.GV_WEBKIT } : {},
    );
    try {
      const { origin, hash } = new URL(panel.url);
      for (const [o, token, body] of [
        ['https://other.invalid', hash, 'mixer'],
        [origin, '', 'mixer'],
        [origin, hash, 'volume:101'],
        [origin, hash, 'play:a'],
      ] as const) {
        const r = await fetch(origin + '/mix', {
          method: 'POST',
          headers: { origin: o, Authorization: 'Bearer ' + token.slice(1) },
          body,
        });
        assert.equal(r.ok, false);
      }
      assert.deepEqual(calls, []);
      const page = await browser.newPage({ viewport: { width: 390, height: 844 } });
      page.setDefaultTimeout(5000);
      await page.goto(panel.url);
      await page.getByRole('slider', { name: 'Editor <b>' }).press('ArrowRight');
      await page.waitForFunction(() => document.querySelector('input:enabled') !== null);
      assert.deepEqual(calls, ['mixer', 'live', 'mix:' + key + ':51', 'mixer', 'live']);
      assert.ok(!page.url().includes(hash));
      assert.equal(
        await page.evaluate(() => document.documentElement.scrollWidth > innerWidth),
        false,
      );
    } finally {
      await browser.close();
      panel.stop();
    }
  });
