import {
  readFileSync,
  writeFileSync,
  cpSync,
  copyFileSync,
  mkdirSync,
  readdirSync,
  mkdtempSync,
} from 'node:fs';
import { join, resolve } from 'node:path';
import { execFileSync } from 'node:child_process';
const personal = resolve(import.meta.dirname, '../..');
const cache = resolve(process.argv[2]);
const work = resolve(process.argv[3]);
if (!readFileSync(join(work, 'lab-only.flag'), 'utf8').includes('full-lab'))
  throw Error('Falta la sesión de laboratorio');
const read = (file: string) => readFileSync(file, 'utf8');
const [url, token, pin] = read(join(work, 'session.txt')).trim().split(/\r?\n/);
const keys = read(join(work, 'buttons.txt')).trim().split(/\r?\n/);
const rc2 = process.argv[4] === '--rc2';
const rc = process.argv[4] === '--rc';
const replica = rc2 || rc || process.argv[4] === '--replica';
if (rc2 && read(join(work, 'rc2.flag')) !== 'rc2') throw Error('Falta host RC2');
const packageId =
  'app.gentlevanguard.deck.' +
  (rc2 ? 'rc2702' : rc ? 'rc2701' : replica ? 'replica27' : 'fulltest27');
const name = rc2
  ? 'GV Deck 2.7 RC2'
  : rc
    ? 'GV Deck 2.7 RC1'
    : replica
      ? 'GV Deck 2.7 Réplica'
      : 'GV Deck 2.7 Prueba';
if (rc) readFileSync(join(work, 'cover.png'));
if (
  !/^https:\/\/(192\.168\.|10\.|172\.(1[6-9]|2\d|3[01])\.)[\d.]+:\d+$/.test(url) ||
  new URL(url).port === '8294' ||
  !/^\w{48}$/.test(token) ||
  !/^[-a-zA-Z0-9+/]{43}=$/.test(pin) ||
  keys.length !== (replica ? 25 : 6) ||
  new Set(keys).size !== keys.length ||
  keys.some((k) => !/^b\/[0-9a-f-]{36}\/[0-9a-f-]{36}$/.test(k))
)
  throw Error('Invalid test session');
const root = mkdtempSync(join(work, 'build-'));
const src = join(personal, 'android'),
  target = join(root, 'personal/android');
mkdirSync(join(target, 'out'), { recursive: true });
for (const f of readdirSync(src))
  if (/\.(java|ts|png|xml)$/.test(f)) copyFileSync(join(src, f), join(target, f));
cpSync(join(src, 'res'), join(target, 'res'), { recursive: true });
for (const f of ['r8-8.9.35.jar', 'zxing-3.5.4.jar'])
  copyFileSync(join(cache, 'out', f), join(target, 'out', f));
for (const f of [
  'design/studio.html',
  'design/mixer.html',
  'Poppins-OFL.txt',
  '../LICENSE',
  '../NOTICE',
  '../THIRD-PARTY-NOTICES',
]) {
  const dest = join(target, '..', f);
  mkdirSync(resolve(dest, '..'), { recursive: true });
  copyFileSync(join(personal, f), dest);
}
function edit(file: string, a: string | RegExp, b: string) {
  const path = join(target, file),
    s = read(path),
    v = s.replace(a, b);
  if (v === s) throw Error('Unexpected input: ' + file);
  writeFileSync(path, v);
}
edit(
  'build.ts',
  /if \(lab\) \{\s*const original[\s\S]*?\n\}/,
  "if(lab)copyFileSync('AndroidManifest.xml',manifest);",
);
edit('build.ts', /if \(lab\) \{\s*const \{ telemetryPreview[\s\S]*?\n\}/, '');
edit('build.ts', 'app.gentlevanguard.deck.lab27', packageId);
edit('AndroidManifest.xml', /android:label="GV Deck"/g, 'android:label="' + name + '"');
edit(
  'AndroidManifest.xml',
  /<intent-filter>\s*<action android:name="android.nfc.action.NDEF_DISCOVERED"[\s\S]*?<\/intent-filter>/,
  '',
);
edit('AndroidManifest.xml', 'app.gentlevanguard.deck.press', packageId + '.press');
edit(
  'AndroidManifest.xml',
  'android:targetActivity=".DeckActivity"',
  'android:targetActivity="app.gentlevanguard.deck.DeckActivity"',
);
edit('PcSession.java', 'url.getPort()!=8294', '!origin.equals("' + url + '")');
edit(
  'PinnedPc.java',
  'boolean renew=code==null;',
  'if(origin!=null)throw new IOException("Prueba aislada"); boolean renew=code==null;',
);
edit('DeckActivity.java', '!origin.endsWith(":8294")', '!origin.equals("' + url + '")');
edit('DeckActivity.java', 'if (state == null) handleLaunch(getIntent());', 'connect(wifi);');
edit(
  'DeckActivity.java',
  'nsd = getSystemService(NsdManager.class);',
  [
    'getSharedPreferences("linkedPc",0).edit().putString("origin","' +
      url +
      '").putString("pin","' +
      pin +
      '").putString("access","' +
      token +
      '").putLong("expires",System.currentTimeMillis()+1800000L).apply();',
    'if(!prefs.contains("labInit")){',
    'prefs.edit().putBoolean("labInit",true).putBoolean("switchRoute",false).putInt("idleDim",1).putInt("idlePanel",2).putString("origin","' +
      url +
      '").apply();',
    replica
      ? 'getSharedPreferences("boardStyles",0).edit().putString("studioAuto:' +
        pin +
        '","").apply();}'
      : 'getSharedPreferences("boardStyles",0).edit()' +
        keys
          .map((key, i) => '.putInt("metric:' + key + '",' + [0, 9, 10, 11, 12, 2][i] + ')')
          .join('') +
        '.apply();}',
    'nsd = getSystemService(NsdManager.class);',
  ].join('\n'),
);
edit(
  'BoardTransport.java',
  /boolean auto=app.getSharedPreferences\("deck",0\).getBoolean\("switchRoute",true\);[\s\S]*?if\(!active\(n\)\) return;/,
  'boolean auto=false;String candidate=origin;if(!active(n))return;',
);
edit(
  'DeckActivity.java',
  /link\.attach\(nativeBoard\.channel\(\)\);/g,
  '/* No phone control in the test session. */',
);
edit('NativeBoard.java', '¿Ejecutar en la PC?', '¿Registrar toque de prueba?');
edit('NativeBoard.java', 'Run on PC?', 'Count test tap?');
edit('NativeBoard.java', 'Executar no PC?', 'Registrar toque de teste?');
if (rc2) {
  edit(
    'BoardTransport.java',
    'listener.catalog(next,keys);',
    `listener.catalog(next,keys);
    if (keys.length()==25 && app instanceof DeckActivity) {
        writer.execute(()->{
            HttpsURLConnection check=null;
            int verified=0;
            try {
                JSONArray rows=new JSONArray();
                for(int i=0;i<keys.length();i++){
                    JSONObject item=keys.getJSONObject(i);
                    rows.put(item.getString("key")+"/"+item.getString("digest"));
                }
                check=open("/lab/check",new JSONObject().put("clientId",owner).put("buttons",rows),n,false);
                try(java.util.Scanner response=new java.util.Scanner(check.getInputStream(),"UTF-8")){
                    verified=new JSONObject(response.useDelimiter("\\\\A").next()).getInt("verified");
                }
            }catch(IOException|JSONException|RuntimeException failed){verified=0;}
            finally { if(check!=null)check.disconnect(); }
            String message=verified+"/25 rutas verificadas sin ejecutar acciones";
            main.post(()->{if(active(n))android.widget.Toast.makeText(app,message,android.widget.Toast.LENGTH_SHORT).show();});
        });
    }`,
  );
}
const result = execFileSync(process.execPath, [join(target, 'build.ts'), '--lab'], {
  encoding: 'utf8',
  windowsHide: true,
});
console.log(result);
const out = result.match(/Lab APK (.+)/)?.[1]?.trim();
if (!out || !out.startsWith(target)) throw Error('No test APK');
const tool = join(
  process.env.ANDROID_HOME!,
  'build-tools/34.0.0',
  process.platform === 'win32' ? 'aapt.exe' : 'aapt',
);
function dump(...args: string[]) {
  return execFileSync(tool, ['dump', ...args], { windowsHide: true, encoding: 'utf8' });
}
const manifest = dump('xmltree', out, 'AndroidManifest.xml');
const badging = dump('badging', out);
if (
  !badging.includes("package: name='" + packageId + "'") ||
  !badging.includes("launchable-activity: name='app.gentlevanguard.deck.DeckActivity'") ||
  !/android:targetActivity[^\n]*="app\.gentlevanguard\.deck\.DeckActivity"/.test(manifest) ||
  /android:targetActivity[^\n]*="\./.test(manifest)
)
  throw Error('Identidad o alias incorrecto en la APK aislada');
copyFileSync(
  out,
  join(
    work,
    rc2
      ? 'GV-Deck-2.7-RC2.apk'
      : rc
        ? 'GV-Deck-2.7-RC1.apk'
        : replica
          ? 'GV-Deck-2.7-Replica.apk'
          : 'GV-Deck-2.7-Prueba.apk',
  ),
  1,
);
