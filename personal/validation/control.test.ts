import { test } from 'node:test';
import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { chromium, webkit } from 'playwright';
import { telemetryPreview } from './telemetry-preview.ts';
import {
  panelTLS,
  setLight,
  homeState,
  obsState,
  parsePair,
  startPanel,
} from '../portable/control.ts';
test('Android permite el teclado en Widgets después de abrir el diálogo', () => {
  // Browser fill() bypasses the Android window flag. Also test the real IME on device.
  const java = readFileSync(new URL('../android/LivePanel.java', import.meta.url), 'utf8');
  const mixer = java.slice(java.indexOf('private void openMixer()'));
  const show = mixer.indexOf('popup.show()');
  const load = mixer.indexOf('view.loadDataWithBaseURL');
  assert.ok(show >= 0 && load > show);
  const setup = mixer.slice(show, load);
  assert.match(setup, /clearFlags\([^)]*FLAG_ALT_FOCUSABLE_IM\)/);
  assert.match(setup, /setSoftInputMode\([^)]*SOFT_INPUT_ADJUST_RESIZE\)/);
  assert.match(setup, /view\.requestFocus\(\)/);
});

test('Android retoma la carpeta de la sesión sin repetir la selección manual', () => {
  const board = readFileSync(new URL('../android/NativeBoard.java', import.meta.url), 'utf8');
  const channel = readFileSync(new URL('../android/BoardTransport.java', import.meta.url), 'utf8');
  const start = board.slice(
    board.indexOf('void start()'),
    board.indexOf('private BoardDesign base'),
  );
  assert.match(start, /transport\.start\(folder\)/);
  assert.doesNotMatch(start, /transport\.(select|press)\(/);
  assert.match(channel, /void start\(String resumeFolder\) \{ subscribe\(resumeFolder,false\);/);
  assert.match(channel, /void select\(String id\) \{ subscribe\(id,true\);/);
});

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
      if (!body.action)
        return {
          volume: 42,
          cpu: 11,
          ram: 19,
          disk: 63,
          rxMbps: 8.25,
          txMbps: 0,
          gpu: 0,
          gpuC: 58,
          otherDisk: 72,
        };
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
      await page.waitForFunction(() => document.querySelector('main input:enabled') !== null);
      assert.deepEqual(calls, ['mixer', 'live', 'mix:' + key + ':51', 'mixer', 'live']);
      await page.click('summary');
      assert.match(await page.innerText('#meters'), /Disco\s+63%/);
      assert.match(await page.innerText('#meters'), /GPU 0%/);
      assert.match(await page.innerText('#meters'), /GPU 58 °C/);
      await page.click('#hardware');
      assert.match(await page.innerText('#legend'), /otros discos/);
      await page.click('#thermal');
      assert.match(await page.innerText('#legend'), /150 °C/);
      assert.match(await page.innerText('#meters'), /Salida 0 Mb\/s/);
      await page.click('#network');
      assert.match(await page.innerText('#legend'), /8.25 Mb\/s/);
      assert.equal(await page.locator('#network').getAttribute('aria-pressed'), 'true');
      await page.click('#size');
      assert.equal(
        await page.locator('#plot').evaluate((c) => c.classList.contains('large')),
        true,
      );
      await page.evaluate(() => Reflect.get(window, 'receive')(null));
      assert.equal(await page.innerText('#meters'), '');
      assert.doesNotMatch(await page.innerText('#legend'), /8.25/);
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
test('El historial descarta muestras antiguas y caduca aunque la PC deje de responder', async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage();
    await page.clock.install();
    await page.addInitScript('window.GVMix={post(){}}');
    await page.goto(new URL('../design/mixer.html', import.meta.url).href);
    await page.evaluate(() => {
      for (let i = 0; i <= 30; i++) {
        Reflect.get(
          window,
          'receive',
        )({ live: { rxMbps: i === 0 ? 999 : 6, txMbps: null }, sessions: [] });
      }
    });
    await page.click('summary');
    await page.click('#network');
    assert.match(await page.innerText('#legend'), /0–6 Mb\/s/);
    assert.match(await page.innerText('#meters'), /Salida —/);
    await page.click('#thermal');
    assert.match(await page.innerText('#legend'), /Sin lectura actual/);
    await page.clock.fastForward(17000);
    assert.match(await page.innerText('#meters'), /Datos vencidos/);
    assert.doesNotMatch(await page.innerText('#legend'), /0–6 Mb\/s/);
  } finally {
    await browser.close();
  }
});

test('Reloj, pausa, vuelta al panel y rotación sin enviar acciones', async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage({ viewport: { width: 360, height: 740 } });
    await page.clock.install();
    await page.addInitScript('window.calls=[];window.GVMix={post(action){calls.push(action)}}');
    await page.goto(new URL('../design/mixer.html', import.meta.url).href);
    await page.click('summary');
    await page.selectOption('#minutes', '1');
    await page.click('#countdown');
    await page.clock.fastForward(10000);
    await page.click('#countdown');
    assert.equal(await page.innerText('#remaining'), '00:50');
    await page.clock.fastForward(20000);
    assert.equal(await page.innerText('#remaining'), '00:50');
    await page.click('#countdown');
    await page.click('summary');
    await page.clock.fastForward(51000);
    await page.click('summary');
    await page.waitForFunction(
      () => document.getElementById('timeStatus')?.textContent === 'Tiempo cumplido',
    );
    await page.click('#resetTime');
    assert.equal(await page.innerText('#remaining'), '01:00');
    await page.click('#zoomTime');
    await page.click('#night');
    await page.click('#rotate');
    await page.clock.fastForward(16000);
    assert.equal(await page.getAttribute('#network', 'aria-pressed'), 'true');
    await page.click('#hardware');
    await page.clock.fastForward(16000);
    assert.equal(await page.getAttribute('#hardware', 'aria-pressed'), 'true');
    assert.equal(await page.getAttribute('#rotate', 'aria-pressed'), 'false');
    assert.equal(
      await page.evaluate(() => document.documentElement.scrollWidth > innerWidth),
      false,
    );
    assert.ok(
      await page.evaluate(() =>
        Reflect.get(window, 'calls').every((action: string) => action === 'mixer'),
      ),
    );
  } finally {
    await browser.close();
  }
});

test('Widgets Android conservan tareas y escalas sin reactivar el espectro', async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage();
    page.setDefaultTimeout(3500);
    await page.route('https://mixer.invalid/**', (route) =>
      route.fulfill({
        contentType: 'text/html',
        body: readFileSync(new URL('../design/mixer.html', import.meta.url), 'utf8'),
      }),
    );
    await page.addInitScript('window.GVMix={post(){}}');
    await page.goto('https://mixer.invalid/');
    await page.click('#widgets');
    assert.match(await page.innerText('#taskScope'), /guardados en esta app/);
    await page.click('article:first-child h2 button');
    await page.locator('article.large .scale').press('End');
    await page.fill('#task', '<img> prueba');
    await page.click('#addTask');
    await page.click('#tasks li button:first-child');
    await page.reload();
    await page.click('#widgets');
    assert.equal(await page.locator('article.large .scale').inputValue(), '180');
    assert.equal(await page.innerText('#tasks button:first-child'), '<img> prueba');
    assert.equal(await page.innerText('#taskCount'), 'Sin pendientes');
    assert.equal(await page.getAttribute('#listen', 'aria-pressed'), 'false');
    await page.click('#tasks li button:last-child');
    await page.reload();
    assert.equal(await page.locator('#tasks li').count(), 0);
  } finally {
    await browser.close();
  }
});

for (const engine of [chromium, webkit])
  test('Widgets de sesión · ' + engine.name(), async () => {
    const calls: string[] = [];
    const key = 'A'.repeat(64);
    const panel = await startPanel(async (_, body) => {
      const action = body.action || 'live';
      calls.push(action);
      if (action === 'info')
        return {
          available: true,
          title: 'Prueba <b>',
          artist: 'Artista',
          key,
          playing: true,
          cover:
            'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=',
        };
      if (action === 'spectrum') return { bands: Array(16).fill(41) };
      if (action === 'weather:Córdoba')
        return { forecast: { place: 'Córdoba', degrees: 0, wind: 5, code: 0 } };
      if (action === 'mixer') return { sessions: [] };
      return { success: true, volume: 0 };
    }, 60000);
    const browser = await engine.launch(
      engine === webkit && process.env.GV_WEBKIT ? { executablePath: process.env.GV_WEBKIT } : {},
    );
    try {
      const page = await browser.newPage({ viewport: { width: 360, height: 740 } });
      page.setDefaultTimeout(4500);
      await page.goto(panel.url);
      await page.waitForSelector('main input');
      assert.ok(!calls.includes('info'));
      await page.click('#widgets');
      await page.waitForFunction(
        () => document.querySelector<HTMLImageElement>('#cover')?.naturalWidth === 1,
      );
      assert.equal(await page.innerText('#song'), 'Prueba <b>');
      await page.selectOption('#provider', 'ytm:');
      await page.waitForSelector('#song:text("Sin reproductor")');
      await page.waitForFunction(() =>
        document.querySelector('#playerStatus')?.textContent?.includes('YouTube'),
      );
      assert.ok(calls.includes('ytm:info'));
      for (const button of ['#playToggle', '#next']) assert.ok(await page.isDisabled(button));
      assert.ok(!calls.some((a) => /^ytm:(play|pause|next|previous):/.test(a)));
      await page.selectOption('#provider', '');
      await page.waitForSelector('#playToggle:enabled');
      await page.click('article:first-child h2 button');
      assert.equal(await page.locator('article.large').count(), 1);
      const scale = page.locator('article.large .scale');
      await scale.press('End');
      assert.equal(await scale.inputValue(), '180');
      assert.equal(
        await page
          .locator('#song')
          .evaluate((e) => parseFloat(getComputedStyle(e).fontSize).toFixed(1)),
        '37.8',
      );
      assert.equal(
        await page.evaluate(() => document.documentElement.scrollWidth > innerWidth),
        false,
      );
      await page.fill('#task', '<img> ejemplo');
      await page.click('#addTask');
      assert.equal(await page.locator('#tasks img').count(), 0);
      await page.click('#tasks button:first-child');
      assert.equal(await page.innerText('#taskCount'), 'Sin pendientes');
      await page.click('#tasks button:last-child');
      await page.click('#undoTask');
      assert.equal(await page.locator('#tasks li').count(), 1);
      assert.ok(!calls.some((a) => a.startsWith('weather:') || a === 'spectrum'));
      await page.fill('#city', 'Córdoba');
      await page.click('#forecast');
      await page.waitForSelector('#weatherValue:text("0 °C")');
      await page.click('#listen');
      await page.waitForFunction(
        () => document.querySelector<HTMLElement>('#bands i')?.style.height === '41%',
      );
      await page.click('#listen');
      page.once('dialog', (d) => d.dismiss());
      await page.click('#next');
      assert.ok(!calls.includes('next:' + key));
      page.once('dialog', (d) => d.accept());
      await page.click('#playToggle');
      await page.waitForSelector('#playerStatus:text("Solicitud aceptada")');
      assert.equal(calls.filter((a) => a === 'pause:' + key).length, 1);
      await page.click('#sound');
      assert.equal(await page.getAttribute('#listen', 'aria-pressed'), 'false');
      assert.ok(!calls.some((a) => a.includes('ejemplo')));
    } finally {
      await browser.close();
      panel.stop();
    }
  });

test('Vista previa de telemetría sin conexión ni perfil', async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage({ viewport: { width: 360, height: 740 } });
    const requests: string[] = [];
    page.on('request', (request) => requests.push(request.url()));
    await page.setContent(telemetryPreview());
    const before = await page.innerText('#meters');
    assert.match(before, /Disco\s+68%/);
    await page.click('#network');
    await page.click('#reload');
    assert.notEqual(before, await page.innerText('#meters'));
    await page.click('#system');
    assert.match(await page.innerText('#legend'), /CPU/);
    assert.deepEqual(requests, []);
  } finally {
    await browser.close();
  }
});

test('Servicios de solo lectura', async () => {
  await assert.rejects(homeState('http://home.local', 'test', 'sensor.temp'));
  assert.equal(
    await homeState('https://home.local', 'test', 'sensor.temp', async (url, init) => {
      assert.equal(url, 'https://home.local/api/states/sensor.temp');
      assert.equal(init?.redirect, 'error');
      return Response.json({ state: '19' });
    }),
    '19',
  );
  const socket = {
    onmessage: null as null | ((event: { data: string }) => void),
    close() {},
    send(data: string) {
      const { op, d } = JSON.parse(data);
      queueMicrotask(() =>
        socket.onmessage?.({
          data: JSON.stringify(
            op === 1
              ? { op: 2 }
              : {
                  op: 7,
                  d: {
                    requestId: d.requestId,
                    requestStatus: {
                      result:
                        d.requestType === 'GetRecordStatus' ||
                        (d.requestType === 'SetCurrentProgramScene' &&
                          d.requestData.sceneName === 'Estudio'),
                    },
                    responseData: { outputActive: true },
                  },
                },
          ),
        }),
      );
    },
  };
  const status = obsState('test', () => socket as unknown as WebSocket);
  socket.onmessage?.({
    data: JSON.stringify({ op: 0, d: { authentication: { salt: 'a', challenge: 'b' } } }),
  });
  assert.equal(await status, 'Grabando');
  const change = obsState('test', () => socket as unknown as WebSocket, 'Estudio');
  socket.onmessage?.({
    data: JSON.stringify({ op: 0, d: { authentication: { salt: 'a', challenge: 'b' } } }),
  });
  assert.equal(await change, 'Escena seleccionada');
});
test('Panel privado y luz habilitada', async () => {
  assert.equal(panelTLS({}), undefined);
  for (const GV_PANEL_IP of ['1.1.1.1', '192.168.1.4'])
    assert.throws(() => panelTLS({ GV_PANEL_IP }), /certificado/);
  await assert.rejects(setLight('https://ha.invalid', 'test', 'lock.front', true), /no válida/);
  await setLight('https://ha.invalid', 'test', 'light.deck', false, async (url, init) => {
    assert.equal(url, 'https://ha.invalid/api/services/light/turn_off');
    assert.equal(init?.method, 'POST');
    assert.equal(init?.body, JSON.stringify({ entity_id: 'light.deck' }));
    return new Response('[]');
  });
});
for (const engine of [chromium, webkit])
  test('Secuencias, dial y tablero · ' + engine.name(), async () => {
    let channel = 40,
      volume = 42,
      presses = 0;
    const writes: number[] = [];
    const panel = await startPanel(async (path, body) => {
      if (path === '/api/gv-board')
        return {
          folder: 'home',
          client: 'test',
          entries: ['Abrir', 'Cerrar'].map((Title, x) => ({
            key: 'b/home/' + x,
            digest: 'a'.repeat(64),
            label: 'Home · tecla',
            window: x ? 'close' : '',
            artwork: { Title: '', ActionTitle: Title },
            x,
            y: 0,
            width: 1,
            height: 1,
            columns: 5,
            rows: 3,
          })),
        };
      if (path === '/api/actions/widget') {
        assert.equal(body.widgetId, '0');
        presses++;
        return { success: true };
      }
      if (body.action === 'mix:' + 'A'.repeat(64) + ':30') {
        channel = 30;
        return { success: true };
      }
      if (body.action === 'mixer')
        return { sessions: [{ name: 'Discord', volume: channel, key: 'A'.repeat(64) }] };
      if (body.action?.startsWith('volume:')) {
        volume = Number(body.action.split(':')[1]);
        writes.push(volume);
        return { success: true };
      }
      return { volume, cpu: 10, ram: 20, muted: false };
    }, 60000);
    const browser = await engine.launch(
      engine === webkit && process.env.GV_WEBKIT ? { executablePath: process.env.GV_WEBKIT } : {},
    );
    try {
      const page = await browser.newPage({ viewport: { width: 390, height: 844 } });
      page.setDefaultTimeout(4500);
      page.on('dialog', (d) => d.accept());
      await page.goto(panel.url);
      await page.getByText('Discord · Audio').waitFor();
      await page.locator('summary').click();
      await page.locator('#dial').press('ArrowUp');
      await page.getByText('43%', { exact: true }).first().waitFor();
      await page.click('#automation');
      await page.click('#add');
      await page.locator('#steps select').nth(5).selectOption({ index: 2 });
      await page.click('#run');
      await page.getByText(/Condición incumplida/).waitFor();
      assert.deepEqual(writes, [43, 30]);
      await page.locator('#steps select').first().selectOption({ index: 1 });
      await page.click('#run');
      await page.click('#stop');
      await page.waitForTimeout(1100);
      assert.deepEqual(writes, [43, 30]);
      await page.getByText('Quitar').last().click();
      await page.locator('#steps select').first().selectOption({ index: 0 });
      await page.locator('.target').selectOption({ index: 1 });
      await page.click('#run');
      await page.getByText('Secuencia completada.').waitFor();
      assert.equal(channel, 30);
      assert.deepEqual(writes, [43, 30]);
      await page.click('#deck');
      await page.getByText('Abrir', { exact: true }).waitFor();
      assert.equal(
        await page
          .locator('#grid')
          .evaluate((el) => getComputedStyle(el).gridTemplateRows.split(' ').length),
        3,
      );
      assert.ok(await page.getByText('Cerrar', { exact: true }).last().isDisabled());
      await page.click('#grid button:first-child');
      await page.getByText('Acción enviada.').waitFor();
      assert.equal(presses, 1);
    } finally {
      await browser.close();
      panel.stop();
    }
  });
test('Una tecla caduca al actualizar y no se repite tras un fallo', async () => {
  let count = 0;
  const panel = await startPanel(async (path) => {
    if (path === '/api/actions/widget') {
      count++;
      throw Error('interrupción');
    }
    return {
      folder: 'home',
      client: 'client',
      entries: [
        {
          key: 'b/home/key',
          digest: 'b'.repeat(64),
          label: 'Home · 1',
          artwork: { Title: 'Editor' },
          x: 0,
          y: 0,
          width: 1,
          height: 1,
          columns: 5,
          rows: 3,
        },
      ],
    };
  }, 15000);
  try {
    const { origin, hash } = new URL(panel.url);
    const post = (body: object) =>
      fetch(origin + '/board', {
        method: 'POST',
        headers: { origin, authorization: 'Bearer ' + hash.slice(1) },
        body: JSON.stringify(body),
      });
    const get = async () =>
      ((await (await post({})).json()) as { buttons: { ref: string }[] }).buttons[0]!.ref;
    const old = await get(),
      fresh = await get();
    assert.equal((await post({ press: old })).status, 409);
    assert.equal((await post({ press: fresh })).status, 503);
    assert.equal((await post({ press: fresh })).status, 409);
    assert.equal(count, 1);
    const manifest = await (await fetch(origin + '/manifest.webmanifest')).text();
    assert.equal(JSON.parse(manifest).start_url, '/');
    assert.ok(!manifest.includes(hash.slice(1)));
  } finally {
    panel.stop();
  }
});
test('Puente móvil simulado · una sesión cerrada no cambia el volumen general', async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage({ viewport: { width: 710, height: 330 } });
    page.setDefaultTimeout(3500);
    const calls: string[] = [];
    page.on('dialog', (d) => d.accept());
    await page.exposeFunction('note', (s: string) => calls.push(s));
    await page.addInitScript(`let reads=0;window.GVMix={post(action){
 window.note(action);setTimeout(()=>receive({live:{volume:41},route:'USB',sessions:reads++===0?[{key:'A'.repeat(64),name:'Spotify',volume:55}]:[]}),10)
 }}`);
    await page.goto(new URL('../design/mixer.html', import.meta.url).href);
    await page.getByText('Spotify · Audio').waitFor();
    assert.ok(await page.locator('#deck').isHidden());
    await page.click('#automation');
    await page.locator('.target').selectOption({ index: 1 });
    await page.click('#run');
    await page.getByText(/Sin conexión o volumen disponible/).waitFor();
    assert.deepEqual(calls, ['mixer', 'mixer']);
  } finally {
    await browser.close();
  }
});

test('La guía distingue el paquete de Windows y la versión interna de Android', () => {
  const read = (path: string) => readFileSync(new URL(path, import.meta.url), 'utf8');
  const version = read('../android/AndroidManifest.xml').match(
    /android:versionName="([^"]+)"/,
  )?.[1];
  const desktop = read('../desktop/Installer.nsi').match(/Name "GV Deck ([\d.]+)"/)?.[1];
  assert.ok(version && desktop);
  for (const path of [
    '../../README.md',
    '../docs/uso.md',
    '../distribution/uso.md',
    '../docs/guia.html',
  ]) {
    const doc = read(path);
    assert.ok(doc.includes('Android ' + version + ' con Windows ' + desktop), path);
    assert.doesNotMatch(
      doc,
      /Instalá la app independiente desde el QR temporal|Paneles en desarrollo/,
    );
  }
  assert.ok(read('../UPGRADE.md').includes('GV-Deck-' + desktop + '-Windows-x64.exe /RESTORE'));
});

test('Widgets ampliados siguen accesibles al girar y salir detiene el espectro', async () => {
  const browser = await chromium.launch();
  try {
    const page = await browser.newPage({ viewport: { width: 360, height: 800 } });
    page.setDefaultTimeout(6000);
    await page.route('https://panel.invalid/**', (route) =>
      route.fulfill({
        contentType: 'text/html',
        body: readFileSync(new URL('../design/mixer.html', import.meta.url), 'utf8'),
      }),
    );
    await page.addInitScript('window.GVMix={post(){}}');
    await page.goto('https://panel.invalid/');
    await page.click('#widgets');
    await page.click('article:first-child h2 button');
    await page.locator('article.large .scale').press('End');
    for (const [width, height] of [
      [360, 800],
      [800, 360],
      [412, 915],
      [915, 412],
      [768, 1024],
    ]) {
      await page.setViewportSize({ width, height });
      assert.ok(
        await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
        String(width),
      );
      for (const selector of ['#task', '#addTask', '#listen', 'article.large .scale']) {
        await page.locator(selector).click({ trial: true });
      }
    }
    await page.click('#listen');
    assert.equal(await page.getAttribute('#listen', 'aria-pressed'), 'true');
    await page.click('#sound');
    await page.click('#widgets');
    assert.equal(await page.getAttribute('#listen', 'aria-pressed'), 'false');
  } finally {
    await browser.close();
  }
});
