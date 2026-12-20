import { test } from 'node:test';
import assert from 'node:assert/strict';
import { chromium, webkit } from 'playwright';
import { readFileSync } from 'node:fs';
import { portableStudio } from '../portable/web.ts';
for (const engine of [chromium, webkit]) {
  test('Estudio sin servidor · ' + engine.name(), async () => {
    const browser = await engine.launch(
      engine === webkit && process.env.GV_WEBKIT ? { executablePath: process.env.GV_WEBKIT } : {},
    );
    try {
      const page = await browser.newPage({ viewport: { width: 390, height: 844 } });
      page.setDefaultTimeout(15000);
      const requests: string[] = [];
      page.on('request', (r) => requests.push(r.url()));
      await page.setContent(portableStudio());
      assert.equal(await page.locator('.key').count(), 15);
      const id = 'a'.repeat(36),
        widget = 'b'.repeat(36);
      const pick = page.waitForEvent('filechooser');
      await page.click('#classic');
      await (
        await pick
      ).setFiles({
        name: 'perfil.json',
        mimeType: 'application/json',
        buffer: Buffer.from(
          JSON.stringify({
            folders: [
              {
                id,
                name: 'Demo',
                widgets: [
                  {
                    id: widget,
                    positionX: 0,
                    positionY: 0,
                    data: '{"label":"Audio","secret":"drop-me"}',
                  },
                ],
              },
            ],
          }),
        ),
      });
      await page.getByRole('button', { name: 'Audio' }).click();
      await page.selectOption('#press', { index: 2 });
      const wait = page.waitForEvent('download');
      await page.click('#apply');
      const download = await wait;
      const bytes = readFileSync(await download.path(), 'utf8');
      assert.equal(JSON.parse(bytes)['b/' + id + '/' + widget].press, 2);
      assert.ok(!bytes.includes('drop-me'));
      assert.ok(!requests.some((r) => /^https?:/.test(r)));
    } finally {
      await browser.close();
    }
  });
}
