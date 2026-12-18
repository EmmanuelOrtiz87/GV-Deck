import type { Client } from './client';

interface Script { id: string; name: string; inputs?: unknown[] }
interface Entry { key: string; label: string }
const guid = /^[a-f\d]{8}-(?:[a-f\d]{4}-){3}[a-f\d]{12}$/i;

function ready(client: Client): boolean {
  const state = client.app.conditions.get();
  return state.authenticated && state.connected && !client.hostLock.state.get().locked && !document.hidden;
}

export async function catalog(client: Client): Promise<Entry[]> {
  if (!ready(client)) throw Error('offline');
  const entries: Entry[] = [];
  for (const folder of client.deck.folders.get()) {
    if (!guid.test(folder.id)) continue;
    for (const w of folder.widgets) {
      if (!guid.test(w.id) || !['ActionButton', 'action-button'].includes(w.type)) continue;
      const label = (w.data as {label?: unknown})?.label;
      const name = typeof label === 'string' ? label.trim().slice(0, 40) : '';
      entries.push({ key: 'b/' + folder.id + '/' + w.id,
        label: folder.name.slice(0, 40) + ' · ' + (w.y + 1) + ' × ' + (w.x + 1) + (name ? ' · ' + name : '') });
    }
  }
  const result = await client.http.get<{scripts: Script[]}>('/api/companion/scripts');
  for (const script of result.scripts || []) {
    if (guid.test(script.id) && !script.inputs?.length)
      entries.push({key: 's/' + script.id, label: 'Script · ' + script.name.slice(0, 80)});
  }
  return entries.slice(0, 256);
}

export async function runQuick(client: Client, pick: Entry): Promise<boolean> {
  const entries = await catalog(client);
  if (!ready(client) || !entries.some(item => item.key === pick.key && item.label === pick.label)) return false;
  const [kind, id, widgetId] = pick.key.split('/');
  const clientId = client.connection.clientId;
  const response = kind === 's'
    ? await client.http.post<{success: boolean}>('/api/companion/scripts/' + id + '/run', { clientId })
    : await client.http.post<{success: boolean}>('/api/actions/execute',
        { widgetId, folderId: id, triggerType: 'onShortPress', clientId });
  return response?.success === true;
}

export async function directWidget(client: Client, key: string, widgetDigest: string): Promise<boolean> {
  const [kind, folderId, widgetId, extra] = key.split('/');
  if (!ready(client) || kind !== 'b' || extra !== undefined || !guid.test(folderId) ||
      !guid.test(widgetId) || !/^[a-f0-9]{64}$/.test(widgetDigest)) return false;
  const folder = client.deck.folders.get().find(f => f.id === folderId);
  if (!folder?.widgets.some(w => w.id === widgetId && ['ActionButton','action-button'].includes(w.type))) return false;
  const result = await client.http.post<{success:boolean}>('/api/actions/widget', {
    folderId, widgetId, widgetDigest, clientId:client.connection.clientId, triggerType:'onShortPress'
  });
  return result?.success === true;
}

// Android transfers one origin-bound port per request. A page message cannot invoke an action.
export function installQuickActions(client: Client): void {
  if (location.protocol !== 'https:' || window.top !== window) return;
  let board: MessagePort | undefined;
  const syncBoard = () => {
    const port = board;
    if (!port) return;
    board = undefined;
    port.onmessage = null;
    port.postMessage('reload');
  };
  client.deck.location.subscribe(syncBoard);
  client.deck.folders.subscribe(syncBoard);
  window.addEventListener('message', event => {
    if (event.source !== null || !['gv-actions-v1','gv-widget-v1','gv-board-v1'].includes(event.data) || event.ports.length !== 1) return;
    const port = event.ports[0];
    const fail = () => port.postMessage('failed');
    let attempts = 0;
    const load = () => {
      if (!ready(client) && ++attempts < 40) { setTimeout(load, 250); return; }
      if (event.data === 'gv-widget-v1') {
        if (!ready(client)) return fail();
        port.onmessage = message => {
          port.onmessage = null;
          if (typeof message.data !== 'string') return fail();
          const [key, digest] = message.data.split(':');
          void directWidget(client, key, digest).then(ok => port.postMessage(ok ? 'sent' : 'failed'), fail);
        };
        port.postMessage('ready');
        return;
      }
      void catalog(client).then(entries => {
        const native = event.data === 'gv-board-v1';
        if (native) board = port;
        port.onmessage = message => {
          port.onmessage = null;
          if (native) {
            if (board !== port) return fail();
            board = undefined;
          }
          const pick = entries.find(item => item.key === message.data);
          if (!pick) return fail();
          void runQuick(client, pick).then(ok => port.postMessage(ok ? 'sent' : 'failed'), fail);
        };
        port.postMessage(JSON.stringify(native ? {folder: client.deck.currentFolder?.id, entries} : entries));
      }, fail);
    };
    load();
  });
}
