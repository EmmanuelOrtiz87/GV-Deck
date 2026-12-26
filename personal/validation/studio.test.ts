import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { chromium } from 'playwright';

test('README presenta la portada y ambas pantallas antes del Estudio', () => {
  const root = new URL('../../', import.meta.url);
  const readme = readFileSync(new URL('README.md', root), 'utf8');
  const names = Array.from(readme.matchAll(/!\[[^\]]+\]\(([^)]+)\)/g), (m) => m[1]!);
  assert.deepEqual(names.slice(0, 3), [
    'cover.png',
    'docs/screenshots/home-windows.png',
    'docs/screenshots/home-android.png',
  ]);
  assert.ok(readme.indexOf('](cover.png)') < readme.indexOf('## '));
  for (const file of names) {
    const png = readFileSync(new URL(file, root));
    assert.equal(png.subarray(0, 8).toString('hex'), '89504e470d0a1a0a');
    assert.ok(png.readUInt32BE(16) >= 640 && png.readUInt32BE(20) >= 320);
  }
});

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
    await page.click('#copyLook');
    await keys.nth(1).click();
    await page.click('#pasteLook');
    const second = () => keys.nth(1).evaluate((n) => getComputedStyle(n).backgroundColor);
    // The initial selection is the general style.
    assert.equal(await second(), 'rgb(255, 0, 0)');
    await page.click('#undo');
    assert.equal(await second(), 'rgb(0, 153, 0)');
    await page.click('#redo');
    assert.equal(await second(), 'rgb(255, 0, 0)');
    await page.click('#undo');
    await keys.first().click();
    await page.locator('#faceBox').getByText('Heredar').click();
    assert.equal(await color(), 'rgb(0, 153, 0)');
    await page.selectOption('#folder', b);
    assert.equal(await color(), 'rgb(255, 0, 0)');
    await page.locator('#backBox').getByText('Negro').click();
    await page.check('#title');
    await page.check('#relief');
    assert.equal(await page.textContent('#store'), 'Personalizar');
    assert.equal(await page.inputValue('#press'), 'Según el diseño');
    await page.selectOption('#press', { index: 4 });
    assert.equal(await page.isDisabled('#pulse'), true);
    await page.click('#inheritPress');
    assert.equal(await page.isDisabled('#pulse'), false);
    await page.selectOption('#press', { index: 3 });
    await page.click('#samplePress');
    await page.click('#undo');
    assert.equal(await page.inputValue('#press'), 'Según el diseño');
    await page.click('#redo');
    await page.click('#library');
    await page.click('#export');
    const data = await page.evaluate(() => JSON.parse(Reflect.get(window, 'message')).data);
    assert.equal(data[b].back, '#000000');
    assert.equal(data[b].relief, true);
    assert.equal(data[b].press, 3);
    assert.equal(data.all.press, undefined);
    assert.equal(data.title, true);
    assert.equal(data.all.action, undefined);
    assert.equal(data.shot, undefined);
    assert.equal(data.layout, undefined);
    await page.click('#store');
    assert.equal(await page.locator('#packs button').count(), 16);
    await page.getByRole('button', { name: 'Boreal' }).click();
    await page.getByRole('button', { name: 'Neón' }).click();
    await page.click('#tryStyle');
    assert.equal(await page.isChecked('#glow'), true);
    await page.selectOption('#metric', { index: 7 });
    await page.selectOption('#anim', { index: 1 });
    await page.click('#smart');
    await page.selectOption('#delay', '3');
    await page.selectOption('#condition', { index: 2 });
    await page.selectOption('#after', '5');
    await page.selectOption('#then', a);
    await page.fill('#process', 'Code.EXE');
    await page.locator('#ruleLight').fill('45');
    await page.selectOption('#ruleFeedback', { index: 3 });
    assert.match(await page.innerText('#rulePreview'), /45%.*Onda y rebote/);
    await page.click('#addRule');
    await page.click('#endRule');
    await page.click('#apply');
    const result = await page.evaluate(() => JSON.parse(Reflect.get(window, 'message')).data);
    assert.deepEqual(result.profiles, [
      { app: 'code', folder: b, light: 45, feedback: 3, condition: 2, delay: 3, after: 5, then: a },
    ]);
    assert.equal(result[b].anim, 1);
    assert.equal(result[b].metric, 7);
    for (const index of [8, 9, 10, 11, 12, 13, 14]) {
      await page.selectOption('#metric', { index });
      await page.click('#apply');
      const next = await page.evaluate(() => JSON.parse(Reflect.get(window, 'message')).data);
      assert.equal(next[b].metric, index);
      assert.equal(next[b].face, result[b].face);
    }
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
    const desktop = await browser.newPage({ viewport: { width: 1080, height: 680 } });
    await desktop.setContent(
      html.replace(
        '<script>',
        `<script>window.chrome={webview:{postMessage:m=>window.last=m,addEventListener:()=>{}}}</script><script>`,
      ),
    );
    await desktop.evaluate(
      (p) =>
        Reflect.get(
          window,
          'receive',
        )({ packet: p, device: 0, devices: ['A', 'B'], received: ['10:05', '10:06'] }),
      packet,
    );
    const cells = desktop.locator('.key');
    await cells.first().dragTo(cells.nth(1));
    assert.equal(
      await cells.nth(1).evaluate((el) => getComputedStyle(el).backgroundColor),
      'rgb(0, 0, 255)',
    );
    await desktop.selectOption('#device', { index: 1 });
    assert.equal(
      await desktop.locator('#device').evaluate((el) => (el as HTMLSelectElement).selectedIndex),
      0,
    );
    assert.equal(await desktop.evaluate(() => Reflect.get(window, 'last').op), 'ready');
    await desktop.click('#apply');
    const published = await desktop.evaluate(() => Reflect.get(window, 'last'));
    assert.equal(published.op, 'publish');
    assert.equal(published.data[layout[1]!.key].face, '#0000ff');
    assert.equal(published.data[layout[1]!.key].action, undefined);
    await cells.first().click();
    await desktop.click('#geometry summary');
    await desktop.selectOption('#wide', '2');
    await desktop.click('#place');
    assert.match(await desktop.innerText('#note'), /Sin espacio/);
    await desktop.selectOption('#row', '2');
    await desktop.click('#place');
    await desktop.click('#library');
    await desktop.locator('#visualKits button').first().click();
    await desktop.click('#apply');
    const updated = await desktop.evaluate(() => Reflect.get(window, 'last'));
    assert.deepEqual(updated.data[layout[0]!.key].cell, [0, 1, 2, 1]);
    for (const [name, metric] of Object.entries({
      Productividad: 6,
      Desarrollo: 1,
      Streaming: 11,
      Multimedia: 5,
      Juegos: 12,
      Hogar: 7,
      GentleVanguard: 2,
    })) {
      await desktop.click('#library');
      await desktop.locator('#visualKits').getByText(name, { exact: true }).click();
      await desktop.click('#apply');
      const design = await desktop.evaluate(() => Reflect.get(window, 'last'));
      assert.equal(design.data[layout[0]!.key].metric, metric);
      assert.deepEqual(design.data[layout[0]!.key].cell, [0, 1, 2, 1]);
    }
    await desktop.close();
  } finally {
    await browser.close();
  }
});
