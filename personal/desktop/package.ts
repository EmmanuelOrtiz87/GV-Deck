// Windows x64. Publish into a new directory, never from an installed copy.
import { execFileSync } from 'node:child_process';
import { cpSync, mkdirSync, renameSync, writeFileSync, existsSync, readdirSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { createHash, randomUUID } from 'node:crypto';
import { readFileSync, lstatSync } from 'node:fs';
import assert from 'node:assert/strict';

const dest = process.argv[2];
const previousIndex = process.argv.indexOf('--upgrade-from');
if (
  previousIndex !== -1 &&
  (!process.argv.includes('--verify') || !process.argv[previousIndex + 1])
)
  throw Error('Use --verify --upgrade-from <previous isolated v0.2>');
const sdk = process.env.DOTNET_ROOT;
if (!dest || !sdk || process.platform !== 'win32')
  throw Error('Windows x64, DOTNET_ROOT and a fresh output directory required');
const root = resolve(import.meta.dirname, '../..');
const out = resolve(dest);
const payload = join(out, 'payload');
const host = join(payload, 'host');
const tool = join(process.env['ProgramFiles(x86)']!, 'NSIS', 'makensis.exe');
const run = (exe: string, ...args: string[]) =>
  execFileSync(exe, args, { cwd: root, windowsHide: true, stdio: 'inherit' });
const copy = (source: string, target: string) =>
  cpSync(resolve(root, source), target, { recursive: true, force: false, errorOnExist: true });
const dotnet = join(sdk, 'dotnet.exe');
const version = readdirSync(join(sdk, 'host/fxr'))
  .filter(
    (v) =>
      /^10\.0\.\d+$/.test(v) &&
      ['Microsoft.NETCore.App', 'Microsoft.AspNetCore.App'].every((f) =>
        existsSync(join(sdk, 'shared', f, v)),
      ),
  )
  .sort((a, b) => Number(b.split('.')[2]) - Number(a.split('.')[2]))[0];
if (!version) throw Error('Missing .NET 10 and ASP.NET Core runtime pair');
mkdirSync(out);
const common = ['-c', 'Release', '-r', 'win-x64', '-m:3'];
run(
  dotnet,
  'publish',
  'host/src/MacroDeckHost',
  ...common,
  '-p:BuildChannel=Production',
  '-p:Version=3.1.2',
  '-o',
  host,
);
run(dotnet, 'publish', 'personal/desktop', ...common, '--self-contained', '-o', payload);
renameSync(join(host, 'MacroDeckHost.exe'), join(host, 'GVDeckHost.exe'));
for (const file of [
  'dotnet.exe',
  'LICENSE.txt',
  'ThirdPartyNotices.txt',
  'host/fxr/' + version,
  'shared/Microsoft.NETCore.App/' + version,
  'shared/Microsoft.AspNetCore.App/' + version,
]) {
  copy(join(sdk, file), join(host, 'runtime', file));
}
for (const file of ['LICENSE', 'NOTICE', 'THIRD-PARTY-NOTICES'])
  if (!existsSync(join(host, file))) copy(file, join(host, file));
copy('ui/web-client/dist', join(host, 'wwwroot'));
copy('ui/angular/dist/desktop-ui/browser', join(host, 'wwwroot/admin'));
copy(
  'ui/angular/dist/desktop-ui/3rdpartylicenses.txt',
  join(host, 'wwwroot/admin/3rdpartylicenses.txt'),
);
copy('personal/docs', join(payload, 'docs'));
writeFileSync(join(host, '.macro-deck-packaged'), '');
const make = (name: string, ...opts: string[]) =>
  run(
    tool,
    '/V2',
    '/INPUTCHARSET',
    'UTF8',
    '/DPAYLOAD=' + payload,
    '/DOUTPUT=' + join(out, name + '.exe'),
    ...opts,
    'personal/desktop/Installer.nsi',
  );
make('GV-Deck-2.7.0-Windows-x64');
if (process.argv.includes('--verify')) {
  const lab = join(out, 'isolated');
  for (const dir of ['menu', 'desktop']) mkdirSync(join(lab, dir), { recursive: true });
  make('test-install', '/DFIXTURE=' + lab, '/DFIXTURE_ID=' + randomUUID());
  run(join(out, 'test-install.exe'), '/S');
  for (const file of [
    'GVDeck.exe',
    'host/GVDeckHost.exe',
    'host/runtime/dotnet.exe',
    'host/wwwroot/admin/index.html',
    'host/wwwroot/admin/gv/Lucide-0.468.0.zip',
    'host/wwwroot/admin/gv/Tabler-3.34.1.zip',
  ]) {
    if (!existsSync(join(lab, 'test/v0.2', file))) throw Error(file);
  }
  console.log('Clean installation OK');
  if (previousIndex !== -1) {
    const source = resolve(process.argv[previousIndex + 1]!);
    if (!existsSync(join(source, 'host/.macro-deck-packaged')))
      throw Error('Missing packaged host');
    const lab = join(out, 'upgrade');
    const active = join(lab, 'test/v0.2');
    const fingerprint = (dir: string) => {
      const hash = createHash('sha256');
      for (const file of readdirSync(dir, { recursive: true, encoding: 'utf8' }).sort()) {
        const path = join(dir, file);
        const stat = lstatSync(path);
        if (stat.isSymbolicLink()) throw Error('Unexpected link in fixture');
        if (stat.isFile())
          hash
            .update(file)
            .update('\0')
            .update(createHash('sha256').update(readFileSync(path)).digest());
      }
      return hash.digest('hex');
    };
    const before = fingerprint(source);
    for (const dir of ['menu', 'desktop']) mkdirSync(join(lab, dir), { recursive: true });
    copy(source, active);
    const marker = join(lab, 'test/private.json');
    writeFileSync(marker, '{"fixture":true}', { flag: 'wx' });
    make('test-upgrade', '/DFIXTURE=' + lab, '/DFIXTURE_ID=' + randomUUID());
    const fixture = join(out, 'test-upgrade.exe');
    run(fixture, '/S');
    assert.equal(fingerprint(active), fingerprint(join(out, 'isolated/test/v0.2')));
    assert.equal(fingerprint(join(lab, 'test/previous-before-270')), before);
    assert.equal(readFileSync(marker, 'utf8'), '{"fixture":true}');
    run(fixture, '/S', '/RESTORE');
    assert.equal(fingerprint(active), before);
    assert.equal(readFileSync(marker, 'utf8'), '{"fixture":true}');
    console.log('Full upgrade and restore OK');
  }
}
