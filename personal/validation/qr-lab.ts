import { request } from 'node:https';
// node personal/validation/qr-lab.ts [--interactive]
// Default: real disposable host + QR + headless Chromium. Only --interactive touches USB.
import assert from 'node:assert/strict';
import { execFileSync, spawn } from 'node:child_process';
import { createHash, createHmac, randomBytes, X509Certificate } from 'node:crypto';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, writeFileSync, rmSync } from 'node:fs';
import { createRequire } from 'node:module';
import { tmpdir } from 'node:os';
import { join, resolve, dirname, basename } from 'node:path';
import { setTimeout as sleep } from 'node:timers/promises';
import { once } from 'node:events';

const app = 'app.gentlevanguard.qrlab';
const here = import.meta.dirname;
const android = resolve(here, '../android');
const cwd =
  process.env.GVDECK_LAB_HOST || join(process.env.LOCALAPPDATA!, 'GV Deck', 'v0.2', 'host');
const dotnet = process.env.GVDECK_DOTNET || 'dotnet';
const dir = mkdtempSync(join(tmpdir(), 'gvdeck-qr-'));
const profile = join(dir, 'profile');
const origin = 'https://127.0.0.1:8394';
const secret = randomBytes(32);
const env: NodeJS.ProcessEnv = {
  ...process.env,
  TEMP: dir,
  TMP: dir,
  GVDECK_DATA_DIRECTORY: profile,
  MACRO_DECK_PORT: '8393',
  MACRO_DECK_HTTPS_PORT: '8394',
  MACRODECK_LOOPBACK_SECRET: secret.toString('hex'),
};
for (const key of ['GVDECK_WIFI_IP', 'GVDECK_PHONE_IP', 'GVDECK_HOST_PORT']) delete env[key];
const host = spawn(join(cwd, 'GVDeckHost.exe'), [], {
  cwd,
  env,
  windowsHide: true,
  stdio: 'ignore',
});
let stage = 'host';
const run = (
  program: string,
  args: string[],
  input?: Buffer | string,
  extra: NodeJS.ProcessEnv = {},
) =>
  execFileSync(program, args, {
    cwd: dir,
    windowsHide: true,
    stdio: 'pipe',
    timeout: 60000,
    input,
    env: { ...process.env, ...extra },
  });
const zxing = join(android, 'out/zxing-3.5.4.jar');
const cp = [dir, zxing].join(';');
const javaArgs = ['-cp', cp, 'app.gentlevanguard.deck.LabDecode'];
async function validate() {
  const file = join(dir, 'gv-deck-host.port');
  for (let i = 0; i < 480 && !existsSync(file) && host.exitCode === null; i++) await sleep(250);
  assert(existsSync(file) && existsSync(join(profile, 'database.db')));
  const port = Number(readFileSync(file, 'utf8'));
  const listeners = run('netstat.exe', ['-ano', '-p', 'tcp'])
    .toString()
    .split(/\r?\n/)
    .map((s) => s.trim().split(/\s+/))
    .filter((c) => c[4] === String(host.pid) && c[2] === '0.0.0.0:0');
  assert.deepEqual(
    listeners.map((c) => c[1]).sort(),
    [8393, 8394, port].map((n) => '127.0.0.1:' + n).sort(),
  );
  stage = 'identidad';
  const base = 'http://127.0.0.1:' + port + '/api/';
  const nonce = randomBytes(16).toString('hex');
  const post = (body: unknown) => ({
    method: 'POST',
    body: JSON.stringify(body),
    headers: { 'Content-Type': 'application/json' },
  });
  const proof = await fetch(base + 'auth/loopback-proof', {
    ...post({ nonce }),
    redirect: 'error',
  });
  assert(
    (await proof.json()).proof ===
      createHmac('sha256', secret)
        .update('macro-deck-loopback-proof:' + nonce)
        .digest('hex'),
  );
  async function api(path: string, body?: unknown) {
    stage = path;
    const opts = body === undefined ? {} : post(body);
    const r = await fetch(base + path, {
      ...opts,
      redirect: 'error',
      signal: AbortSignal.timeout(5000),
      headers: { ...opts.headers, 'X-MacroDeck-Loopback-Secret': secret.toString('hex') },
    });
    stage += ' ' + r.status;
    assert(r.ok);
    return r.status === 204 ? null : r.json();
  }
  const count = async () => (await api('devices')).devices.length;
  assert(!(await api('auth/status')).setupComplete);
  await api('auth/setup', {
    username: 'labuser',
    password: 'A9!a' + randomBytes(16).toString('hex'),
  });
  assert((await count()) === 0);
  console.log('Host aislado, cuenta temporal y cero dispositivos verificados.');
  stage = 'compilar QR';
  // PairQr fixes the production port. Adapt that one literal only in a temporary copy.
  const source = readFileSync(resolve(here, '../desktop/PairQr.cs'), 'utf8');
  assert(source.includes(':8294|'));
  writeFileSync(join(dir, 'PairQr.cs'), source.replace(':8294|', ':8394|'));
  writeFileSync(
    join(dir, 'Program.cs'),
    'var code=Console.ReadLine()!; var expiry=DateTimeOffset.Parse(Console.ReadLine()!); Console.OpenStandardOutput().Write(args.Length==0 ? PairQr.Render("127.0.0.1",code,expiry) : PairQr.Render("192.168.1.9",code,expiry,Convert.FromBase64String(Console.ReadLine()!)));',
  );
  writeFileSync(
    join(dir, 'Lab.csproj'),
    '<Project Sdk="Microsoft.NET.Sdk"><PropertyGroup><TargetFramework>net10.0</TargetFramework><OutputType>Exe</OutputType><ImplicitUsings>enable</ImplicitUsings></PropertyGroup><ItemGroup><Reference Include="QRCoder"><HintPath>' +
      resolve(cwd, '../QRCoder.dll') +
      '</HintPath></Reference></ItemGroup></Project>',
  );
  run(dotnet, [
    'build',
    'Lab.csproj',
    '--disable-build-servers',
    '-p:NuGetAudit=false',
    '-o',
    'bin-lab',
  ]);
  stage = 'compilar lector';
  assert(
    createHash('sha256').update(readFileSync(zxing)).digest('hex') ===
      '71de5d89341b5fcf5dd89da7f44e84d825d0e084cdf3ec77c9abe26b0f0ceb13',
  );
  run('javac', [
    '--release',
    '11',
    '-cp',
    zxing,
    '-d',
    dir,
    join(here, 'LabDecode.java'),
    join(here, 'NativePairLab.java'),
    join(android, 'PinnedPc.java'),
    join(android, 'QrData.java'),
    join(android, 'Endpoint.java'),
  ]);
  const { code, expiresAt } = await api('auth/pairing-code', {});
  stage = 'render QR';
  const png = run(dotnet, ['bin-lab/Lab.dll'], code + '\n' + expiresAt + '\n');
  stage = 'leer QR';
  const script = run('java', ['-Djava.awt.headless=true', ...javaArgs], png).toString();
  assert(script.includes(code) && script.includes(origin));
  console.log('QR de Windows leído por ZXing y QrData. Origen distinto y vencimiento rechazados.');
  if (process.argv.includes('--interactive') || process.argv.includes('--build-apk')) buildLab();
  if (process.argv.includes('--interactive')) {
    await interactive(png, count);
  } else {
    stage = 'certificado';
    const leaf = new X509Certificate(readFileSync(join(profile, 'keys/public-tls.crt.pem')));
    assert(leaf.checkIP('127.0.0.1'));
    const pin = createHash('sha256')
      .update(leaf.publicKey.export({ type: 'spki', format: 'der' }))
      .digest('base64');
    stage = 'Chromium';
    const { chromium, webkit, devices } = createRequire(import.meta.url)('playwright');
    if (process.env.GVDECK_WEBKIT) {
      stage = 'WebKit móvil de laboratorio';
      const mobile = await webkit.launch({
        headless: true,
        executablePath: process.env.GVDECK_WEBKIT,
      });
      try {
        // The disposable loopback CA isn't installed in WebKit. This context has no user data.
        const screen = await mobile.newPage({
          ...devices['iPhone 13'],
          ignoreHTTPSErrors: true,
        });
        await screen.route('**/*', (r: any) =>
          new URL(r.request().url()).origin === origin ? r.continue() : r.abort(),
        );
        const errors: string[] = [];
        screen.on('pageerror', (e: Error) => errors.push(e.name));
        stage = 'WebKit navegación';
        await screen.goto(origin + '/');
        stage = 'WebKit formulario';
        await screen.waitForSelector('form.wc-login input[name=pairing-code]', { timeout: 12000 });
        for (const viewport of [
          { width: 390, height: 844 },
          { width: 844, height: 390 },
        ]) {
          await screen.setViewportSize(viewport);
          assert(
            await screen.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1),
          );
        }
        assert.deepEqual(errors, []);
        console.log('WebKit móvil · vinculación visible sin desborde en ambas orientaciones');
      } finally {
        await mobile.close();
      }
      stage = 'Chromium';
    }
    const browser = await chromium.launch({
      headless: true,
      args: ['--ignore-certificate-errors-spki-list=' + pin, '--no-proxy-server'],
    });
    try {
      const page = await browser.newPage();
      await page.route('**/*', (r: any) =>
        new URL(r.request().url()).origin === origin ? r.continue() : r.abort(),
      );
      stage = 'WebView simulado';
      await page.goto(origin + '/');
      await page.waitForSelector('form.wc-login input[name=pairing-code]', {
        state: 'attached',
        timeout: 10000,
      });
      stage = 'canjear QR';
      const redeemed = page.waitForResponse(origin + '/api/auth/device-enrollment/redeem', {
        timeout: 10000,
      });
      assert(await page.evaluate(script));
      assert((await redeemed).status() === 200);
      assert((await count()) === 1);
      stage = 'sesión de laboratorio';
      const session = (await page.context().cookies(origin)).find(
        (c: any) => c.name === 'md_access_8394',
      );
      assert(session);
      stage = 'catálogo HTTPS';
      const result = await new Promise<number>((resolve, reject) => {
        const req = request(
          origin + '/api/gv-board',
          {
            ca: readFileSync(join(profile, 'keys/public-tls.ca.crt.pem')),
            method: 'POST',
            headers: {
              'Content-Type': 'application/json',
              Authorization: 'Bearer ' + session.value,
            },
          },
          (res) => {
            console.log('Estado del flujo', res.statusCode);
            if (res.statusCode !== 200) {
              res.destroy();
              resolve(res.statusCode || 0);
              return;
            }
            let data = '';
            res.setEncoding('utf8').on('data', (chunk) => {
              data += chunk;
              if (!data.includes('\n')) return;
              try {
                const frame = JSON.parse(data.split('\n')[0]);
                resolve(
                  frame.folder &&
                    frame.client.startsWith('android-') &&
                    Array.isArray(frame.entries) &&
                    typeof frame.art === 'object' &&
                    frame.entries.every((e: any) => Object.hasOwn(e, 'artwork'))
                    ? 200
                    : 0,
                );
              } catch (e) {
                reject(e);
              }
              res.destroy();
            });
            res.on('error', reject);
            res.on('end', () => resolve(0));
          },
        );
        req.on('error', reject);
        req.setTimeout(8000, () => req.destroy(new Error('Timeout')));
        req.end('{"manual":false,"folder":null,"artwork":true}');
      });
      console.log('Panel nativo de laboratorio HTTP', result);
      assert.equal(result, 200);
      stage = 'estado y controles de laboratorio';
      function live(path: string, body: object) {
        return new Promise<{ code: number; data: any }>((resolve, reject) => {
          const req = request(
            origin + '/api/gv-live' + path,
            {
              ca: readFileSync(join(profile, 'keys/public-tls.ca.crt.pem')),
              method: 'POST',
              headers: {
                'Content-Type': 'application/json',
                Authorization: 'Bearer ' + session.value,
              },
            },
            (res) => {
              let data = '';
              res.setEncoding('utf8').on('data', (chunk) => {
                data += chunk;
              });
              res.on('error', reject);
              res.on('end', () => {
                try {
                  resolve({
                    code: res.statusCode || 0,
                    data: res.statusCode === 200 ? JSON.parse(data) : null,
                  });
                } catch (e) {
                  reject(e);
                }
              });
            },
          );
          req.on('error', reject);
          req.setTimeout(8000, () => req.destroy(new Error('Timeout')));
          req.end(JSON.stringify(body));
        });
      }
      const initial = await live('', {});
      console.log('Indicadores HTTPS', initial.code);
      assert.equal(initial.code, 200);
      await sleep(1100);
      const { data } = await live('', {});
      for (const key of ['cpu', 'ram'])
        assert(Number.isInteger(data[key]) && data[key] >= 0 && data[key] <= 100, key);
      stage = 'campos de telemetría';
      // The host omits null readings such as battery on desktop PCs.
      const allowed = ['app', 'battery', 'cpu', 'design', 'media', 'muted', 'ram', 'volume'];
      for (const key of Object.keys(data)) assert(allowed.includes(key), key);
      const removed = await live('/control', {});
      stage = 'ruta retirada HTTP ' + removed.code;
      const missing = await live('/missing-route', {});
      assert([403, 404, 405].includes(missing.code));
      assert.equal(removed.code, missing.code);
      console.log('Telemetría local y rechazo de ruta retirada OK', removed.code);
      stage = 'reutilización';
      const status = await page.evaluate(
        async (token: string) =>
          (
            await fetch('/api/auth/device-enrollment/redeem', {
              method: 'POST',
              credentials: 'omit',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ token }),
            })
          ).status,
        code,
      );
      assert(status === 401 || status === 403);
      assert((await count()) === 1);
      console.log(
        'Chromium HTTPS vinculó un dispositivo y rechazó el segundo uso del QR (HTTP ' +
          status +
          ').',
      );
    } finally {
      await browser.close();
    }
    stage = 'vinculación TLS nativa';
    const fresh = await api('auth/pairing-code', {});
    const nativePng = run(
      dotnet,
      ['bin-lab/Lab.dll', 'native'],
      fresh.code + '\n' + fresh.expiresAt + '\n' + leaf.raw.toString('base64') + '\n',
    );
    run(
      'java',
      ['-Djava.awt.headless=true', '-cp', cp, 'app.gentlevanguard.deck.NativePairLab'],
      nativePng,
    );
    console.log('GVD2 verificado. Certificado, canje, renovación y rechazo de reutilización.');
  }
}
try {
  await validate();
} catch (error) {
  console.error('Falló la etapa ' + stage, error instanceof Error ? error.name : 'Error');
  process.exitCode = 1;
} finally {
  if (host.exitCode === null && host.signalCode === null) {
    const closed = once(host, 'exit');
    host.kill();
    await closed;
  }
  if (dirname(dir) === resolve(tmpdir()) && /^gvdeck-qr-[\w-]{6}$/.test(basename(dir)))
    rmSync(dir, { recursive: true, maxRetries: 5 });
}

function buildLab() {
  stage = 'APK de laboratorio';
  const sdk = process.env.ANDROID_HOME!;
  const bt = join(sdk, 'build-tools', '34.0.0');
  const lib = join(sdk, 'platforms', 'android-34', 'android.jar');
  const d8 = join(android, 'out/r8-8.9.35.jar');
  assert(
    createHash('sha256').update(readFileSync(d8)).digest('hex') ===
      '204b2fc2b0f4e888dc0ef748b58090def1bf4185068d36abbb94841dbc7107a8',
  );
  for (const folder of ['res/xml', 'res/raw', 'classes'])
    mkdirSync(join(dir, folder), { recursive: true });
  const ca = readFileSync(join(profile, 'keys/public-tls.ca.crt.pem'), 'utf8');
  assert(ca.includes('BEGIN CERTIFICATE') && !ca.includes('PRIVATE KEY'));
  writeFileSync(join(dir, 'res/raw/lab.pem'), ca);
  writeFileSync(
    join(dir, 'res/xml/network.xml'),
    '<network-security-config><base-config cleartextTrafficPermitted="false"><trust-anchors><certificates src="@raw/lab"/></trust-anchors></base-config></network-security-config>',
  );
  writeFileSync(
    join(dir, 'AndroidManifest.xml'),
    `<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="${app}" android:versionCode="1">
    <uses-sdk android:minSdkVersion="29" android:targetSdkVersion="34"/>
    <uses-permission android:name="android.permission.INTERNET"/>
    <uses-permission android:name="android.permission.CAMERA"/>
    <application android:allowBackup="false" android:label="GV Deck QR Lab" android:networkSecurityConfig="@xml/network" android:theme="@android:style/Theme.Material.NoActionBar">
      <activity android:name="app.gentlevanguard.deck.DeckActivity" android:exported="true"/>
    </application></manifest>`,
  );
  const aapt = join(bt, 'aapt2.exe');
  run(aapt, ['compile', '--dir', 'res', '-o', 'resources.zip']);
  run(aapt, [
    'link',
    '--manifest',
    'AndroidManifest.xml',
    '-I',
    lib,
    '-o',
    'raw.apk',
    'resources.zip',
  ]);
  run('javac', [
    '--release',
    '11',
    '-encoding',
    'UTF-8',
    '-cp',
    lib + ';' + zxing,
    '-d',
    'classes',
    join(here, 'DeckActivity.java'),
    ...['PairQr.java', 'QrData.java', 'Endpoint.java'].map((f) => join(android, f)),
  ]);
  run('jar', ['cf', 'src.jar', '-C', 'classes', '.']);
  run('java', [
    '-cp',
    d8,
    'com.android.tools.r8.D8',
    '--min-api',
    '29',
    '--lib',
    lib,
    '--output',
    dir,
    'src.jar',
    zxing,
  ]);
  run('jar', ['uf', 'raw.apk', 'classes.dex']);
  run(join(bt, 'zipalign.exe'), ['4', 'raw.apk', 'aligned.apk']);
  const pass = { LAB_PASS: randomBytes(32).toString('hex') };
  run(
    'keytool',
    [
      '-genkeypair',
      '-alias',
      'lab',
      '-keyalg',
      'RSA',
      '-validity',
      '1',
      '-keystore',
      'lab.p12',
      '-storepass:env',
      'LAB_PASS',
      '-dname',
      'CN=GV Deck QR Lab',
    ],
    undefined,
    pass,
  );
  const signer = join(bt, 'lib/apksigner.jar');
  run(
    'java',
    [
      '-jar',
      signer,
      'sign',
      '--ks',
      'lab.p12',
      '--ks-pass',
      'env:LAB_PASS',
      '--out',
      'lab.apk',
      'aligned.apk',
    ],
    undefined,
    pass,
  );
  run('java', ['-jar', signer, 'verify', 'lab.apk']);
  assert(
    run(aapt, ['dump', 'badging', 'lab.apk'])
      .toString()
      .includes("package: name='" + app + "'"),
  );
  console.log('APK independiente compilado, firmado y verificado.');
}

async function interactive(png: Buffer, count: () => Promise<number>) {
  const adb = (...args: string[]) =>
    run(join(process.env.ANDROID_HOME!, 'platform-tools', 'adb.exe'), ['-d', ...args])
      .toString()
      .trim();
  const map = 'tcp:8394';
  stage = 'USB';
  assert(adb('get-state') === 'device');
  assert(!adb('shell', 'pm', 'list', 'packages', '-u', app).includes('package:' + app));
  adb('reverse', '--no-rebind', map, map);
  let installed = false;
  try {
    assert(adb('install', '--no-incremental', 'lab.apk').includes('Success'));
    installed = true;
    adb('shell', 'am', 'start', '-n', app + '/app.gentlevanguard.deck.DeckActivity');
    const viewer = spawn('javaw', [...javaArgs, 'show'], {
      cwd: dir,
      windowsHide: true,
      stdio: ['pipe', 'ignore', 'ignore'],
    });
    viewer.stdin.end(png);
    try {
      console.log(
        'Pulsá Escanear QR de prueba, permití la cámara una vez, apuntá al QR y confirmá.',
      );
      for (let n = 0; n < 240 && viewer.exitCode === null; n++) {
        await sleep(1000);
        if ((await count()) === 1) {
          console.log('El servidor de laboratorio registró un dispositivo por USB.');
          await sleep(6000);
          return;
        }
      }
      stage = 'sin vinculación USB';
      throw Error();
    } finally {
      if (viewer.exitCode === null) viewer.kill();
    }
  } finally {
    try {
      if (installed) assert(adb('uninstall', app).includes('Success'));
    } finally {
      if (/ tcp:8394 tcp:8394$/m.test(adb('reverse', '--list'))) adb('reverse', '--remove', map);
    }
  }
}
