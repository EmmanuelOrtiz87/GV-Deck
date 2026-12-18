import { createHash } from 'node:crypto';
import { copyFileSync, constants, existsSync, lstatSync, mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { DatabaseSync, backup } from 'node:sqlite';
import assert from 'node:assert/strict';

function inventory(root: string, folder = ''): Record<string, string> {
  const files: Record<string, string> = {};
  for (const name of readdirSync(join(root, folder))) {
    const rel = join(folder, name);
    const file = join(root, rel);
    const stat = lstatSync(file);
    assert(!stat.isSymbolicLink(), 'Unexpected link in source');
    if (stat.isDirectory()) Object.assign(files, inventory(root, rel));
    else {
      assert(stat.isFile());
      files[rel] = createHash('sha256').update(readFileSync(file)).digest('hex');
    }
  }
  return files;
}

function copyChecked(src: string, dest: string) {
  const before = inventory(src);
  for (const entry of readdirSync(src,{recursive:true,withFileTypes:true})) {
    if (entry.isDirectory()) mkdirSync(join(dest,entry.parentPath.slice(src.length),entry.name),{recursive:true});
  }
  mkdirSync(dest, {recursive: true});
  for (const rel of Object.keys(before)) {
    mkdirSync(dirname(join(dest, rel)), {recursive: true});
    copyFileSync(join(src, rel), join(dest, rel), constants.COPYFILE_EXCL);
  }
  assert.deepEqual(inventory(dest), before);
  assert.deepEqual(inventory(src), before, 'Source changed during copy');
  return before;
}

function inspect(data: string) {
  let folders = 0, buttons = 0, icons = 0;
  const actions = new Map<string, number>();
  const profiles = readdirSync(join(data,'profiles')).filter(name => name.endsWith('.json'));
  const packs = join(data,'icons','packs');
  const available = new Set<string>();
  for (const pack of readdirSync(packs)) {
    const path = join(packs,pack,'icons');
    if (existsSync(path)) for (const id of readdirSync(path)) {
      if (readdirSync(join(path,id)).some(f => f.endsWith('.webp'))) available.add(id);
    }
  }
  for (const file of profiles) {
    const profile = JSON.parse(readFileSync(join(data,'profiles',file),'utf8'));
    for (const folder of profile.folders) {
      folders++;
      for (const widget of folder.widgets) {
        assert.equal(widget.type,'ActionButton','Review new widget type before migration');
        const config = JSON.parse(widget.data);
        buttons++;
        if (config.icon?.type === 'icon-pack') {
          assert(available.has(config.icon.reference),'Missing custom icon');
          icons++;
        }
        for (const flow of JSON.parse(config.flows)) for (const action of flow.children) {
          assert(['app.macro-deck.keyboard','app.macro-deck.system'].includes(action.integrationId),
            'Review external integration before migration');
          actions.set(action.actionId,(actions.get(action.actionId) ?? 0)+1);
        }
      }
    }
  }
  return {profiles: profiles.length, folders, buttons, icons, actions:Object.fromEntries(actions)};
}

async function main() {
  const source = join(process.env.APPDATA!, 'MacroDeck');
  const target = join(process.env.APPDATA!, 'GVDeck');
  const data = join(source,'data');
  const expected = inspect(data);
  console.log(expected);
  if (process.argv[2] === 'verify') {
    for (const part of ['profiles',join('icons','packs'),'fonts','integration-data','scripts','automations']) {
      const actual = inventory(join(target,'data',part));
      for (const [rel,hash] of Object.entries(inventory(join(data,part)))) {
        if (!rel.endsWith('.bak')) assert.equal(actual[rel],hash,'Changed file in '+part+' ('+rel+')');
      }
    }
    assert.deepEqual(inspect(join(target,'data')),expected);
    return;
  }
  assert.equal(process.argv[2],'init');
  assert(!existsSync(target),'GVDeck already exists. Refusing to overwrite.');
  const saved = join(process.env.LOCALAPPDATA!,'GVDeckSnapshots',String(Date.now()));
  mkdirSync(saved,{recursive:true});
  const manifest = copyChecked(data,join(saved,'data'));
  const db = new DatabaseSync(join(source,'database.db'),{readOnly:true});
  try { await backup(db,join(saved,'database.db')); } finally { db.close(); }
  const snapshot = new DatabaseSync(join(saved,'database.db'),{readOnly:true});
  try { assert.equal(snapshot.prepare('PRAGMA quick_check').get()?.quick_check,'ok'); }
  finally { snapshot.close(); }
  for (const part of ['keys','config','store','plugins','resources']) {
    copyChecked(join(source,part),join(saved,part));
  }
  writeFileSync(join(saved,'data-sha256.json'),JSON.stringify(manifest),{flag:'wx'});
  console.log('Private snapshot',saved);
  mkdirSync(target);
  for (const part of ['profiles','icons','fonts','integration-data','scripts','automations']) {
    copyChecked(join(saved,'data',part),join(target,'data',part));
  }
  assert.deepEqual(inspect(join(target,'data')),expected);
}
void main().catch(error => { console.error(error); process.exitCode=1; });


