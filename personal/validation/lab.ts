// GV Deck: temporary second server. No production data, LAN listeners or admin forwarding.
import {execFileSync, spawn} from 'node:child_process';
import {mkdtempSync, existsSync, readFileSync} from 'node:fs';
import {join} from 'node:path';
import {tmpdir} from 'node:os';
import {setTimeout as sleep} from 'node:timers/promises';
import assert from 'node:assert/strict';

const cwd = process.env.GVDECK_LAB_HOST || join(process.env.LOCALAPPDATA!, 'GV Deck', 'v0.2', 'host');
const adb = (...args:string[]) => execFileSync(join(process.env.ANDROID_HOME!, 'platform-tools','adb.exe'),
  ['-d', ...args], {windowsHide:true, timeout:9000,encoding:'utf8'}).trim();
const component = 'app.gentlevanguard.deck/.DeckActivity';
for (const name of ['wifi','settings','open','usb','invalid']) {
  const resolution = adb('shell','cmd','package','resolve-activity','--brief','-a',
    'android.nfc.action.NDEF_DISCOVERED','-d','gvdeck://'+name);
  assert.equal(resolution.includes(component), name !== 'invalid', name);
}
console.log('NDEF: 4 destinos registrados y uno desconocido rechazado');
const path = mkdtempSync(join(tmpdir(),'gvdeck-test-'));
const portFile = join(path,'gv-deck-host.port');
const env = {...process.env, TEMP:path,TMP:path,GVDECK_DATA_DIRECTORY:join(path,'profile'), MACRO_DECK_PORT:'8393',MACRO_DECK_HTTPS_PORT:'8394'};
for (const name of ['GVDECK_WIFI_IP','GVDECK_PHONE_IP','GVDECK_HOST_PORT','MACRODECK_LOOPBACK_SECRET']) delete (env as NodeJS.ProcessEnv)[name];
const host = spawn(join(cwd,'GVDeckHost.exe'),[],{cwd,env,windowsHide:true,stdio:'ignore'});
const mapping = 'tcp:8393';
let mapped = false;
try {
  for(let n=0;n<100 && !existsSync(portFile) && host.exitCode===null;n++) await sleep(200);
  assert(existsSync(portFile),'La instancia temporal no inició');
  assert(existsSync(join(path,'profile','database.db')));
  assert.notEqual(Number(readFileSync(portFile,'utf8')),8393);
  const listeners = execFileSync('netstat.exe',['-ano','-p','tcp'],{encoding:'utf8',windowsHide:true})
    .split(/\r?\n/).map(line=>line.trim().split(/\s+/)).filter(cols=>cols[4]===String(host.pid));
  assert(listeners.some(c=>c[1]==='127.0.0.1:8393' && c[2]==='0.0.0.0:0'));
  assert(!listeners.some(c=>c[2]==='0.0.0.0:0' && !c[1].startsWith('127.0.0.1:')));
  adb('reverse','--no-rebind',mapping,mapping);
  mapped=true;
  for (const port of [8293,8393]) {
    const r=await fetch('http://127.0.0.1:'+port+'/',{signal:AbortSignal.timeout(4000)});
    assert.equal(r.status,200);
    assert((await r.text()).includes('macro-deck-ui-commit'));
  }
  const response=adb('shell',"(printf 'GET / HTTP/1.0\\r\\nHost: 127.0.0.1:8393\\r\\n\\r\\n' ; sleep 1) | nc -w 4 127.0.0.1 8393");
  assert(/^HTTP\/\d\.\d 200/.test(response) && response.includes('macro-deck-ui-commit'));
  console.log('PC 8293 y 8393 OK. Android → 8393 OK. Instancia temporal',host.pid);
  if(process.argv.includes('--interactive')) await sleep(120000);
} finally {
  try {
    if(mapped && / tcp:8393 tcp:8393$/m.test(adb('reverse','--list'))) adb('reverse','--remove',mapping);
  } finally {
    if(host.exitCode===null) host.kill();
  }
}
