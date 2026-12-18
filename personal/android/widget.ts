import { copyFileSync, existsSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { join, win32 } from 'node:path';

const titles = ['WhatsApp', 'Codex', 'OpenCode', 'YouTube', 'Chrome', 'Explorer'];
const uuid = /^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/i;
type Action = {actionId:string; parameters:{name:string; value:unknown}[]};
function indexOf(action: Action) {
  const value = (key:string) => action.parameters.find(p => p.name === key)?.value;
  if (action.actionId === 'open-website' && /^https:\/\/(www\.)?youtube\.com\/?$/i.test(String(value('url')))) return 3;
  if (action.actionId !== 'launch-application' || value('runAsAdmin') === true) return -1;
  const exe = win32.basename(String(value('path'))).toLowerCase();
  const args = String(value('arguments') || '');
  if (exe === 'explorer.exe') {
    if (!args) return 5;
    if (/^shell:AppsFolder\\5319275A\.WhatsAppDesktop_/i.test(args)) return 0;
    if (/^shell:AppsFolder\\OpenAI\.Codex_/i.test(args)) return 1;
  }
  if (!args && exe === 'opencode-desktop.exe') return 2;
  if (!args && exe === 'chrome.exe') return 4;
  return -1;
}

// Resolve personal defaults only from one unambiguous local profile. Never ship paths or command lines.
export function widgetDefaults(values:string, drawable:string) {
  const data = join(process.env.APPDATA!, 'GVDeck','data');
  const dir = join(data,'profiles');
  const files = existsSync(dir) ? readdirSync(dir).filter(p=>p.endsWith('.json')) : [];
  const keys = titles.map(()=>'');
  const labels = titles.map(()=>'');
  const icons = titles.map(()=>'');
  if(files.length===1) {
    const profile = JSON.parse(readFileSync(join(dir,files[0]),'utf8'));
    for(const folder of profile.folders) for(const widget of folder.widgets) {
      if(folder.name!=='Home' || widget.type!=='ActionButton' || !uuid.test(folder.id) || !uuid.test(widget.id)) continue;
      const config = JSON.parse(widget.data);
      const actions = JSON.parse(config.flows || '[]').flatMap((f:{children:Action[]})=>f.children);
      if(actions.length!==1 || !actions[0]) continue;
      const i = indexOf(actions[0]);
      if(i<0) continue;
      if(keys[i]) { keys[i]='duplicate'; continue; }
      keys[i]='b/'+folder.id+'/'+widget.id;
      labels[i]='Home · '+(widget.positionY+1)+' × '+(widget.positionX+1);
      if(uuid.test(config.icon?.reference)) icons[i]=config.icon.reference;
    }
  }
  const complete = keys.every(k=>k.startsWith('b/'));
  for (let i=0;i<titles.length;i++) {
    const packDir=join(data,'icons','packs');
    const file=complete && icons[i] && readdirSync(packDir).map(p=>join(packDir,p,'icons',icons[i],'128.webp')).find(p=>existsSync(p));
    if(file) copyFileSync(file,join(drawable,'quick'+i+'.webp'));
    else copyFileSync('gv.png',join(drawable,'quick'+i+'.png'));
  }
  const array=(name:string, items:string[])=>'<string-array translatable="false" name="'+name+'">'+
    items.map(s=>'<item>'+(complete?s:'')+'</item>').join('')+'</string-array>';
  writeFileSync(join(values,'quick_defaults.xml'),'<resources>'+array('titles',titles)+array('keys',keys)+array('labels',labels)+'</resources>');
  console.log('Widget 2x3',complete ? 'OK '+titles.join(', ') : 'manual '+keys.map((k,i)=>k.startsWith('b/')?'':titles[i]).filter(Boolean).join(', '));
}
