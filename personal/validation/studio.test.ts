import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { chromium } from 'playwright';

test('Estudio visual conserva la herencia y exporta solo estilos', async () => {
  const browser = await chromium.launch({ headless: true });
  try {
    const page = await browser.newPage({ viewport: { width: 864, height: 544 } });
    const a = 'a'.repeat(36),
      b = 'b'.repeat(36);
    const layout = [a, b].flatMap((id, i) =>
      [0, 1].map((x) => ({
        key: 'b/' + id + '/' + String(x).repeat(36),
        name: 'Logo ' + x,
        group: 'Panel ' + i,
        x,
        y: 0,
        rows: 3,
        cols: 5,
      })),
    );
    const packet = {
      layout,
      folder: a,
      styles: {
        v: 1,
        all: { face: '#ff0000', action: 'discard' },
        [a]: { face: '#009900' },
        [layout[0]!.key]: { face: '#0000ff' },
      },
    };
    const html = readFileSync(new URL('../design/studio.html', import.meta.url), 'utf8');
    await page.setContent(
      html.replace(
        '<script>',
        `<script>window.GVStudio={post:m=>{document.title=JSON.parse(m).op;window.message=m}}</script><script>`,
      ),
    );
    await page.evaluate((p) => Reflect.get(window, 'receive')({ packet: p }), packet);
    const keys = page.locator('.key');
    assert.equal(await keys.count(), 15);
    const color = () => keys.first().evaluate((n) => getComputedStyle(n).backgroundColor);
    assert.equal(await color(), 'rgb(0, 0, 255)');
    await keys.first().click();
    await page.locator('#faceBox').getByText('Heredar').click();
    assert.equal(await color(), 'rgb(0, 153, 0)');
    await page.selectOption('#folder', b);
    assert.equal(await color(), 'rgb(255, 0, 0)');
    await page.locator('#backBox').getByText('Negro').click();
    await page.check('#title');
    await page.check('#relief');
    await page.click('#library');
    await page.click('#export');
    const data = await page.evaluate(() => JSON.parse(Reflect.get(window, 'message')).data);
    assert.equal(data[b].back, '#000000');
    assert.equal(data[b].relief, true);
    assert.equal(data.title, true);
    assert.equal(data.all.action, undefined);
    assert.equal(data.shot, undefined);
    assert.equal(data.layout, undefined);
    await page.click('#store');
    assert.equal(await page.locator('#packs button').count(), 6);
    await page.getByRole('button', { name: 'Boreal' }).click();
    await page.getByRole('button', { name: 'Neón' }).click();
    await page.click('#tryStyle');
    assert.equal(await page.isChecked('#glow'), true);
    await page.click('#smart');
    await page.fill('#process', 'Code.EXE');
    await page.click('#addRule');
    await page.click('#endRule');
    await page.click('#apply');
    const result = await page.evaluate(() => JSON.parse(Reflect.get(window, 'message')).data);
    assert.deepEqual(result.profiles, [{ app: 'code', folder: b }]);
    assert.equal(result[b].bounce, true);
    assert.equal(result[b].face, '#103349');
    assert.equal(result.auto, undefined);
    for (const [width, height] of [
      [864, 544],
      [792, 384],
      [360, 740],
    ]) {
      await page.setViewportSize({ width, height });
      assert.ok(
        await page.evaluate(
          () =>
            document.querySelector('nav')!.getBoundingClientRect().top >=
            document.querySelector('header')!.getBoundingClientRect().bottom - 1,
        ),
      );
    }
  } finally {
    await browser.close();
  }
});
