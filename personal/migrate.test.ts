import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mkdirSync, mkdtempSync, writeFileSync, readFileSync, readdirSync, existsSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { spawnSync } from 'node:child_process';
import { DatabaseSync } from 'node:sqlite';

test('Private migration keeps empty directories, protects account data and never overwrites', () => {
  const root = mkdtempSync(join(tmpdir(),'gv-deck-test-'));
  const src = join(root,'MacroDeck');
  const dst = join(root,'GVDeck');
  const env = {...process.env, APPDATA:root, LOCALAPPDATA:root};
  const run = (mode:string) => spawnSync(process.execPath,[join(import.meta.dirname,'migrate.ts'),mode],{env,encoding:'utf8',windowsHide:true});
  for (const part of ['data/profiles','data/fonts','data/icons/packs','data/integration-data','data/scripts','data/automations','config','keys','store','plugins','resources']) {
    mkdirSync(join(src,part),{recursive:true});
  }
  const db = new DatabaseSync(join(src,'database.db'));
  db.exec('create table example(id integer)');
  db.close();
  const rel = 'data/profiles/demo.json';
  const widget = {type:'ActionButton',data:JSON.stringify({flows:'[]'})};
  const original = JSON.stringify({folders:[{widgets:[widget]}]});
  writeFileSync(join(src,rel),original);
  const initial = run('init');
  assert.equal(initial.status,0,initial.stderr);
  assert.equal(existsSync(join(dst,'database.db')),false);
  assert.equal(existsSync(join(dst,'keys')),false);
  assert.equal(readdirSync(join(root,'GVDeckSnapshots')).length,1);
  assert.equal(run('verify').status,0);
  writeFileSync(join(dst,rel),'edited');
  assert.notEqual(run('verify').status,0);
  assert.notEqual(run('init').status,0);
  assert.equal(readFileSync(join(dst,rel),'utf8'),'edited');
  assert.equal(readFileSync(join(src,rel),'utf8'),original);
});
