// Windows only. Exercise the actual NSIS logic against tiny dummy files; never open GV Deck.
import { execFileSync, spawnSync } from 'node:child_process';
import { randomUUID } from 'node:crypto';
import {
  mkdtempSync,
  mkdirSync,
  readFileSync,
  writeFileSync,
  existsSync,
  renameSync,
  cpSync,
} from 'node:fs';
import { join, resolve, dirname } from 'node:path';
import { tmpdir } from 'node:os';
import assert from 'node:assert/strict';

const nsis = join(process.env['ProgramFiles(x86)']!, 'NSIS', 'makensis.exe');
const source = resolve(import.meta.dirname, '../desktop/Installer.nsi');
const root = mkdtempSync(join(tmpdir(), 'gvdeck test-'));
const make = (...args: string[]) =>
  execFileSync(nsis, ['/V2', '/INPUTCHARSET', 'UTF8', ...args], {
    windowsHide: true,
    stdio: 'inherit',
  });
const data = (path: string, value = 'dummy') => {
  mkdirSync(dirname(path), { recursive: true });
  writeFileSync(path, value, { flag: 'wx' });
};
function fixture(path: string, version: string) {
  for (const file of [
    'GVDeck.dll',
    'host/LICENSE',
    'host/GVDeckHost.exe',
    'host/runtime/dotnet.exe',
    'host/.macro-deck-packaged',
    'host/wwwroot/index.html',
    'host/wwwroot/admin/index.html',
    'docs/uso.md',
    'Panel-080.ico',
  ])
    data(join(path, file), version);
  const stub = join(root, version + '.nsi');
  data(
    stub,
    [
      'Unicode True',
      'RequestExecutionLevel user',
      'OutFile "' + join(path, 'GVDeck.exe') + '"',
      'VIProductVersion ' + version,
      'VIAddVersionKey ProductName "GV Deck"',
      'VIAddVersionKey FileVersion "' + version + '"',
      'VIAddVersionKey FileDescription "Fixture"',
      'VIAddVersionKey LegalCopyright "Fixture"',
      'Section',
      'SectionEnd',
    ].join('\n'),
  );
  make(stub);
}
const payload = join(root, 'payload'),
  old = join(root, 'old');
const project = readFileSync(join(dirname(source), 'GVDeck.csproj'), 'utf8');
const release = project.match(/<Version>(\d+\.\d+\.\d+)<\/Version>/)?.[1];
assert.ok(release, 'Expected a three-part Windows release version');
const targetVersion = release + '.0';
const suffix = release.replaceAll('.', '');
fixture(payload, targetVersion);
fixture(old, '1.6.0.0');
const scenario = (name: string, fail = false) => {
  const dir = join(root, name);
  const active = join(dir, 'test/v0.2');
  const previous = join(dir, `test/previous-before-${suffix}`);
  const saved = join(dir, `test/reverted-${suffix}`);
  const exe = join(dir, 'test-gv-installer.exe');
  mkdirSync(join(dir, 'menu'), { recursive: true });
  mkdirSync(join(dir, 'desktop'));
  data(join(dir, 'test/private.json'), 'unchanged');
  make(
    '/DFIXTURE=' + dir,
    '/DFIXTURE_ID=' + randomUUID(),
    '/DOUTPUT=' + exe,
    '/DPAYLOAD=' + payload,
    ...(fail ? ['/DFIXTURE_FAIL'] : []),
    source,
  );
  if (name === 'upgrade-2.7.0.0') {
    const metadata = JSON.parse(
      execFileSync(
        'powershell.exe',
        [
          '-NoProfile',
          '-NonInteractive',
          '-Command',
          '(Get-Item -LiteralPath $env:GV_TEST_SETUP).VersionInfo | Select-Object ProductName,ProductVersion,FileVersion,CompanyName,OriginalFilename | ConvertTo-Json -Compress',
        ],
        { windowsHide: true, encoding: 'utf8', env: { ...process.env, GV_TEST_SETUP: exe } },
      ),
    );
    assert.deepEqual(metadata, {
      ProductName: 'GV Deck',
      ProductVersion: targetVersion,
      FileVersion: targetVersion,
      CompanyName: 'GentleVanguard',
      OriginalFilename: 'GV-Deck-' + release + '-Windows-x64.exe',
    });
    console.log('PE metadata OK', targetVersion);
  }
  const run = (success: boolean, ...args: string[]) => {
    const r = spawnSync(exe, ['/S', ...args], { windowsHide: true, timeout: 30000 });
    assert.ifError(r.error);
    assert.equal(
      r.status === 0,
      success,
      name + ' ' + args.join(' ') + ' status ' + r.status + ' at ' + dir,
    );
    assert.equal(readFileSync(join(dir, 'test/private.json'), 'utf8'), 'unchanged');
  };
  return { dir, active, previous, saved, run };
};
const version = (dir: string) => readFileSync(join(dir, 'GVDeck.dll'), 'utf8');
for (const from of ['2.1.0.0', '2.6.0.0', '2.7.0.0']) {
  const upgrade = scenario('upgrade-' + from);
  fixture(upgrade.active, from);
  upgrade.run(true);
  assert.equal(version(upgrade.active), targetVersion);
  assert.equal(version(upgrade.previous), from);
  upgrade.run(true, '/RESTORE');
  assert.equal(version(upgrade.active), from);
  assert.equal(version(upgrade.saved), targetVersion);
}
const newer = scenario('newer');
fixture(newer.active, '2.7.2.0');
newer.run(false);
assert.equal(version(newer.active), '2.7.2.0');
const v25 = scenario('upgrade250');
fixture(v25.active, '2.5.0.0');
data(join(v25.dir, 'test/previous-before-250/marker'), '2.4');
v25.run(true);
assert.equal(version(v25.active), targetVersion);
assert.equal(version(v25.previous), '2.5.0.0');
v25.run(true, '/RESTORE');
assert.equal(version(v25.active), '2.5.0.0');
assert.equal(readFileSync(join(v25.dir, 'test/previous-before-250/marker'), 'utf8'), '2.4');
const v24 = scenario('upgrade240');
fixture(v24.active, '2.4.0.0');
v24.run(true);
assert.equal(version(v24.active), targetVersion);
v24.run(true, '/RESTORE');
assert.equal(version(v24.active), '2.4.0.0');
const previousRelease = scenario('upgrade230');
fixture(previousRelease.active, '2.3.0.0');
previousRelease.run(true);
assert.equal(version(previousRelease.active), targetVersion);
previousRelease.run(true, '/RESTORE');
assert.equal(version(previousRelease.active), '2.3.0.0');
const latest = scenario('upgrade220');
fixture(latest.active, '2.2.0.0');
latest.run(true);
assert.equal(version(latest.active), targetVersion);
latest.run(true, '/RESTORE');
assert.equal(version(latest.active), '2.2.0.0');
const stable = scenario('upgrade200');
fixture(stable.active, '2.0.0.0');
stable.run(true);
assert.equal(version(stable.active), targetVersion);
stable.run(true, '/RESTORE');
assert.equal(version(stable.active), '2.0.0.0');
const oldPatch = scenario('upgrade191');
fixture(oldPatch.active, '1.9.1.0');
oldPatch.run(true);
assert.equal(version(oldPatch.active), targetVersion);
oldPatch.run(true, '/RESTORE');
assert.equal(version(oldPatch.active), '1.9.1.0');
const v19 = scenario('upgrade19');
fixture(v19.active, '1.9.0.0');
v19.run(true);
assert.equal(version(v19.active), targetVersion);
v19.run(true, '/RESTORE');
assert.equal(version(v19.active), '1.9.0.0');
const intermediate = scenario('intermediate');
fixture(intermediate.active, '1.7.0.0');
const v18 = scenario('upgrade18');
fixture(v18.active, '1.8.0.0');
v18.run(true);
assert.equal(version(v18.active), targetVersion);
intermediate.run(true);
assert.equal(version(intermediate.active), targetVersion);
const update = scenario('upgrade');
cpSync(old, update.active, { recursive: true });
data(join(update.active, 'extra.txt'));
update.run(false, '/RESTOR');
assert.equal(version(update.active), '1.6.0.0');
// Use a shared read handle on the dummy host to exercise the in-use check.
const busy = spawnSync(
  'powershell.exe',
  [
    '-NoProfile',
    '-NonInteractive',
    '-Command',
    '$f=[System.IO.File]::OpenRead($env:FIXTURE_HOST); try { & $env:FIXTURE_EXE /S | Out-Null; exit $LASTEXITCODE } finally { $f.Dispose() }',
  ],
  {
    windowsHide: true,
    timeout: 30000,
    env: {
      ...process.env,
      FIXTURE_EXE: join(update.dir, 'test-gv-installer.exe'),
      FIXTURE_HOST: join(update.active, 'host/GVDeckHost.exe'),
    },
  },
);
assert.ifError(busy.error);
assert.equal(busy.status, 2);
assert.equal(version(update.active), '1.6.0.0');
update.run(true);
assert.equal(version(update.active), targetVersion);
assert.equal(version(update.previous), '1.6.0.0');
assert(existsSync(join(update.previous, 'extra.txt')));
update.run(false);
update.run(true, '/RESTORE');
assert.equal(version(update.saved), targetVersion);
assert.equal(version(update.active), '1.6.0.0');
assert(existsSync(join(update.active, 'extra.txt')));
update.run(false, '/RESTORE');
const broken = scenario('interrupted', true);
cpSync(old, broken.active, { recursive: true });
broken.run(false);
assert.equal(version(broken.active), '1.6.0.0');
const clean = scenario('clean');
clean.run(true);
assert.equal(version(clean.active), targetVersion);
assert(existsSync(join(clean.dir, 'desktop', 'GV Deck.lnk')));
assert(existsSync(join(clean.dir, 'menu', 'GV Deck.lnk')));
clean.run(false);
const unknown = scenario('foreign');
data(join(unknown.active, 'unknown.txt'));
unknown.run(false);
assert(existsSync(join(unknown.active, 'unknown.txt')));
const recover = scenario('missing-active');
cpSync(old, recover.active, { recursive: true });
renameSync(recover.active, recover.previous);
recover.run(true, '/RESTORE');
assert.equal(version(recover.active), '1.6.0.0');
console.log(
  'NSIS OK: instalación, actualización, reversión, interrupción, ruta desconocida y recuperación. Fixtures:',
  root,
);
