import { createHash } from 'node:crypto';
import { execFileSync } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { tmpdir } from 'node:os';
import assert from 'node:assert/strict';

// Read-only installation smoke test. Never fetch a pairing code, profile or credential.
const app = join(
  process.env.LOCALAPPDATA!,
  'GV Deck',
  process.argv.includes('--native') ? 'v1.9' : 'v0.2',
);
const portFile = join(tmpdir(), 'gv-deck-host.port');
for (let attempt = 0; !existsSync(portFile) && attempt < 60; attempt++) {
  await new Promise((resolve) => setTimeout(resolve, 500));
}
assert(existsSync(portFile), 'El servidor local no publicó su puerto en 30 segundos');
const port = Number(readFileSync(portFile, 'utf8').trim());
assert(Number.isInteger(port) && port > 0 && port < 65536 && ![8293, 8294].includes(port));
const read = (url: string) => fetch(url, { redirect: 'manual', signal: AbortSignal.timeout(4500) });
const panel = await read('http://127.0.0.1:8293/');
assert.equal(panel.status, 200);
const commit = (html: string) =>
  html.match(/name="macro-deck-ui-commit" content="([a-f0-9]+)"/)?.[1];
const expected = commit(readFileSync(join(app, 'host/wwwroot/index.html'), 'utf8'));
assert(expected && expected.length >= 7);
assert.equal(commit(await panel.text()), expected);
const build = await read('http://127.0.0.1:8293/api/system/build-info');
assert.equal(build.status, 200);
assert.equal(
  (await build.json()).commit,
  expected,
  'Host y panel compilados desde revisiones distintas',
);
console.log('Panel local y revisión instalada OK', expected);
for (const endpoint of [8293, port]) {
  const board = await fetch('http://127.0.0.1:' + endpoint + '/api/gv-board', {
    method: 'POST',
    body: '{}',
    headers: { 'Content-Type': 'application/json' },
    redirect: 'manual',
    signal: AbortSignal.timeout(4500),
  });
  assert([401, 403].includes(board.status), 'El panel nativo requiere vinculación');
  for (const route of ['gv-live', 'gv-media']) {
    const res = await fetch('http://127.0.0.1:' + endpoint + '/api/' + route, {
      method: 'POST',
      body: '{}',
      headers: { 'Content-Type': 'application/json' },
      redirect: 'manual',
      signal: AbortSignal.timeout(4500),
    });
    assert([401, 403].includes(res.status), route + ' requiere vinculación');
  }
  const history = await read('http://127.0.0.1:' + endpoint + '/api/gv-phone/history');
  assert([401, 403, 404].includes(history.status), 'El historial requiere al editor de Windows');
  const audio = await read('http://127.0.0.1:' + endpoint + '/api/gv-volume');
  assert([401, 403].includes(audio.status), 'El volumen requiere autenticación');
  const response = await read('http://127.0.0.1:' + endpoint + '/api/gv-phone');
  assert(
    [401, 403, 404].includes(response.status),
    'Respuesta inesperada del control de pantalla sin autenticar',
  );
}
console.log('Acceso anónimo rechazado en ambos puertos');
const distribution = process.argv.includes('--distribution');
for (const file of distribution
  ? ['uso', 'contexto']
  : ['uso', 'tecnico', 'funcional', 'comparativa', 'contexto']) {
  assert.equal(
    readFileSync(join(app, 'docs', file + '.md'), 'utf8'),
    readFileSync(
      join(
        import.meta.dirname,
        distribution && file === 'uso' ? '../distribution' : '../docs',
        file + '.md',
      ),
      'utf8',
    ),
  );
}
console.log('Documentación instalada OK');
if (process.argv.includes('--usb')) {
  const adb = join(process.env.ANDROID_HOME!, 'platform-tools', 'adb.exe');
  const result = execFileSync(
    adb,
    ['-d', 'shell', 'dumpsys', 'package', 'app.gentlevanguard.deck'],
    { windowsHide: true, encoding: 'utf8' },
  );
  const manifest = readFileSync(
    join(import.meta.dirname, '../android/AndroidManifest.xml'),
    'utf8',
  );
  const version = manifest.match(/android:versionName="([^"]+)"/)?.[1];
  assert(version && result.match(/versionName=([^\s]+)/)?.[1] === version);
  const query = (...args: string[]) =>
    execFileSync(adb, ['-d', 'shell', ...args], { windowsHide: true, encoding: 'utf8' }).trim();
  const path = query('pm', 'path', '--user', '0', 'app.gentlevanguard.deck')
    .split(/\r?\n/)[0]
    .replace(/^package:/, '');
  assert(/^\/data\/app\/[A-Za-z0-9_~=./-]+\/base\.apk$/.test(path), 'Ruta de paquete inesperada');
  const installed = query('sha256sum', path).split(/\s/)[0];
  const apk = readFileSync(
    join(
      import.meta.dirname,
      process.argv.includes('--personal')
        ? '../android/out/GV-Deck-personal.apk'
        : '../android/out/GV-Deck.apk',
    ),
  );
  assert.equal(
    installed,
    createHash('sha256').update(apk).digest('hex'),
    'El APK instalado difiere de la compilación local',
  );
  console.log('Versión e integridad del APK instalado OK', version);
  // Opt-in. Keep the native board in front with a CPU, RAM or volume indicator enabled.
  if (process.argv.includes('--indicator')) {
    for (let i = 0; i < 2; i++) {
      if (i) await new Promise((resolve) => setTimeout(resolve, 6500));
      const tree = execFileSync(adb, ['-d', 'exec-out', 'uiautomator', 'dump', '/dev/stdout'], {
        windowsHide: true,
        encoding: 'utf8',
        timeout: 12000,
      });
      const nodes = tree.match(/<node\b[^>]*>/g) ?? [];
      assert(
        nodes.some(
          (node) =>
            node.includes('package="app.gentlevanguard.deck"') &&
            /content-desc="[^"]* · (CPU|RAM|Volumen|Volume) (100|[1-9]?\d)%"/.test(node),
        ),
        'Se esperaba una lectura numérica sobre una tecla del panel nativo',
      );
    }
    console.log('Indicador de tecla con sesión activa OK');
  }
}
