import { execFileSync } from 'node:child_process';
import { createHash, randomBytes } from 'node:crypto';
import {
  cpSync,
  copyFileSync,
  existsSync,
  mkdirSync,
  mkdtempSync,
  readFileSync,
  writeFileSync,
} from 'node:fs';
import { join, resolve } from 'node:path';

import { widgetDefaults } from './widget.ts';
import { wakeMac } from './wake.ts';
import { qrJar, qrLicense } from './qr.ts';
process.chdir(import.meta.dirname);
const qr = qrJar();
// SDK 34's D8 8.2 crashes on ZXing's stripped source attributes.
const d8 = resolve('out/r8-8.9.35.jar');
const compiler = existsSync(d8)
  ? readFileSync(d8)
  : new Uint8Array(
      await (
        await fetch(
          'https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.9.35/r8-8.9.35.jar',
        )
      ).arrayBuffer(),
    );
if (
  createHash('sha256').update(compiler).digest('hex') !==
  '204b2fc2b0f4e888dc0ef748b58090def1bf4185068d36abbb94841dbc7107a8'
)
  throw Error('D8 8.9.35 · SHA-256 incorrecto');
if (!existsSync(d8)) writeFileSync(d8, compiler, { flag: 'wx' });
const sdk = process.env.ANDROID_HOME;
if (!sdk) throw new Error('Falta ANDROID_HOME');
const bt = join(sdk, 'build-tools', '34.0.0');
const lib = join(sdk, 'platforms', 'android-34', 'android.jar');
const tool = (name: string) => join(bt, name + (process.platform === 'win32' ? '.exe' : ''));
function run(program: string, ...args: string[]) {
  execFileSync(program, args, { windowsHide: true, stdio: 'inherit' });
}
mkdirSync('out', { recursive: true });
const tmp = mkdtempSync(resolve('out/build-'));
const classes = join(tmp, 'classes');
const drawable = join(tmp, 'res/drawable-nodpi');
mkdirSync(classes);
const xml = join(tmp, 'res/xml');
const raw = join(tmp, 'res/raw');
const values = join(tmp, 'res/values');
for (const dir of [xml, raw, values]) mkdirSync(dir, { recursive: true });
writeFileSync(
  join(values, 'theme.xml'),
  `<resources>
  <style name="DeckTheme" parent="@android:style/Theme.Material.NoActionBar">
    <item name="android:colorAccent">#67e8f9</item>
    <item name="android:windowBackground">#0b1020</item>
    <item name="android:colorBackground">#1a1f2a</item>
    <item name="android:alertDialogTheme">@style/DeckDialog</item>
  </style>
  <style name="DeckDialog" parent="@android:style/Theme.Material.Dialog.Alert">
    <item name="android:colorAccent">#67e8f9</item>
    <item name="android:colorBackground">#1a1f2a</item>
    <item name="android:dialogCornerRadius">24dp</item>
  </style>
</resources>`,
);
const saved = join(process.env.LOCALAPPDATA!, 'GVDeck', 'wifi.json');
const pc =
  process.argv.includes('--personal') && existsSync(saved)
    ? JSON.parse(readFileSync(saved, 'utf8')).pc
    : '';
if (
  pc &&
  (typeof pc !== 'string' ||
    !/^(?:10\.|192\.168\.|172\.(?:1[6-9]|2\d|3[01])\.)[\d.]+$/.test(pc) ||
    pc.split('.').length !== 4 ||
    pc.split('.').some((v: string) => String(Number(v)) !== v || Number(v) > 255))
) {
  throw new Error('IP de GV Deck inválida');
}
if (pc) {
  const cert = readFileSync(
    join(process.env.APPDATA!, 'GVDeck/keys/public-tls.ca.crt.pem'),
    'utf8',
  );
  if (!cert.includes('BEGIN CERTIFICATE') || cert.includes('PRIVATE KEY'))
    throw new Error('Certificado público inválido');
  writeFileSync(join(raw, 'gv_authority.pem'), cert);
}
writeFileSync(
  join(values, 'wifi.xml'),
  '<resources><string name="wifi_origin">' +
    (pc ? 'https://' + pc + ':8294' : '') +
    '</string><string name="wake_mac" translatable="false">' +
    wakeMac(pc) +
    '</string></resources>',
);
writeFileSync(
  join(xml, 'network_security_config.xml'),
  '<network-security-config><base-config cleartextTrafficPermitted="false"/>' +
    '<domain-config cleartextTrafficPermitted="true"><domain>127.0.0.1</domain></domain-config>' +
    (pc
      ? '<domain-config cleartextTrafficPermitted="false"><domain>' +
        pc +
        '</domain><trust-anchors><certificates src="@raw/gv_authority"/></trust-anchors></domain-config>'
      : '') +
    '</network-security-config>',
);
mkdirSync(drawable, { recursive: true });
copyFileSync('gv.png', join(drawable, 'gv.png'));
cpSync('res', join(tmp, 'res'), { recursive: true });
// Give Spanish an explicit qualifier so Android doesn't prefer a secondary en-US locale.
mkdirSync(join(tmp, 'res/values-es'), { recursive: true });
copyFileSync('res/values/pc_status.xml', join(tmp, 'res/values-es/pc_status.xml'));
widgetDefaults(values, drawable);
const archive = join(tmp, 'resources.zip');
const apk = join(tmp, 'raw.apk');
run(tool('aapt2'), 'compile', '--dir', join(tmp, 'res'), '-o', archive);
run(
  tool('aapt2'),
  'link',
  '--manifest',
  'AndroidManifest.xml',
  '-I',
  lib,
  '-o',
  apk,
  '--java',
  tmp,
  archive,
);
run(
  'javac',
  '--release',
  '11',
  '-parameters',
  '-encoding',
  'UTF-8',
  '-cp',
  [lib, qr].join(process.platform === 'win32' ? ';' : ':'),
  '-d',
  classes,
  join(tmp, 'app/gentlevanguard/deck/R.java'),
  'StatusWidget.java',
  'SmallWidget.java',
  'WidgetSlots.java',
  'NativeBoard.java',
  'BoardTransport.java',
  'LivePanel.java',
  'BoardDesign.java',
  'ActionWidget.java',
  'WidgetPress.java',
  'QuickActions.java',
  'PairQr.java',
  'QrData.java',
  'PinnedPc.java',
  'PcSession.java',
  'Wake.java',
  'WakePacket.java',
  'PanelService.java',
  'DeckWidget.java',
  'DeckActivity.java',
  'PhoneLink.java',
  'Connections.java',
  'Endpoint.java',
);
run(
  'javac',
  '--release',
  '11',
  '-parameters',
  '-cp',
  classes,
  '-d',
  tmp,
  'EndpointTest.java',
  'DeviceTest.java',
  'WakeTest.java',
  'BoardDesignTest.java',
  'WidgetSlotsTest.java',
);
run(
  'java',
  '-cp',
  [tmp, classes].join(process.platform === 'win32' ? ';' : ':'),
  'app.gentlevanguard.deck.WidgetSlotsTest',
);
for (const test of ['BoardDesignTest'])
  run(
    'java',
    '-cp',
    [tmp, classes].join(process.platform === 'win32' ? ';' : ':'),
    'app.gentlevanguard.deck.' + test,
  );
run(
  'java',
  '-cp',
  [tmp, classes].join(process.platform === 'win32' ? ';' : ':'),
  'app.gentlevanguard.deck.WakeTest',
);
run(
  'java',
  '-cp',
  [tmp, classes].join(process.platform === 'win32' ? ';' : ':'),
  'app.gentlevanguard.deck.EndpointTest',
);
run(
  'java',
  '-cp',
  [tmp, classes].join(process.platform === 'win32' ? ';' : ':'),
  'app.gentlevanguard.deck.DeviceTest',
);
run('jar', 'cf', join(tmp, 'src.jar'), '-C', classes, '.');
run(
  'java',
  '-cp',
  d8,
  'com.android.tools.r8.D8',
  '--min-api',
  '29',
  '--lib',
  lib,
  '--output',
  tmp,
  join(tmp, 'src.jar'),
  qr,
);
const legal = join(tmp, 'assets', 'legal');
mkdirSync(legal, { recursive: true });
qrLicense(legal);
copyFileSync('../Poppins-OFL.txt', join(legal, 'Poppins-OFL.txt'));
for (const file of ['LICENSE', 'NOTICE', 'THIRD-PARTY-NOTICES']) {
  copyFileSync(resolve('../..', file), join(legal, file));
}
run('jar', 'uf', apk, '-C', tmp, 'classes.dex', '-C', tmp, 'assets');
run(tool('zipalign'), '4', apk, join(tmp, 'aligned.apk'));
mkdirSync('signing', { recursive: true, mode: 0o700 });
const key = 'signing/gv-deck.p12';
const pass = 'signing/password';
if (!existsSync(key) && !existsSync(pass)) {
  writeFileSync(pass, randomBytes(32).toString('hex'), { flag: 'wx', mode: 0o600 });
}
process.env.GV_DECK_PASS = readFileSync(pass, 'utf8');
if (!existsSync(key)) {
  run(
    'keytool',
    '-genkeypair',
    '-alias',
    'gvdeck',
    '-keyalg',
    'RSA',
    '-keysize',
    '3072',
    '-validity',
    '10000',
    '-keystore',
    key,
    '-storepass:env',
    'GV_DECK_PASS',
    '-dname',
    'CN=GV Deck Personal',
  );
}
const signer = join(bt, 'lib/apksigner.jar');
const output = join(tmp, 'GV-Deck.apk');
run(
  'java',
  '-jar',
  signer,
  'sign',
  '--ks',
  key,
  '--ks-pass',
  'env:GV_DECK_PASS',
  '--out',
  output,
  join(tmp, 'aligned.apk'),
);
delete process.env.GV_DECK_PASS;
run('java', '-jar', signer, 'verify', '--verbose', output);
copyFileSync(
  output,
  process.argv.includes('--personal') ? 'out/GV-Deck-personal.apk' : 'out/GV-Deck.apk',
);
