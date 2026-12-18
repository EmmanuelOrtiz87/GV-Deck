import type { Client } from './client';
import { catalog, runQuick, directWidget } from './quick-actions';

describe('Android quick actions', () => {
  const id = '67342cba-de09-4e65-9349-9776291b372e';
  function setup() {
    const post = jasmine.createSpy().and.resolveTo({success: true});
    const lock = {locked:false};
    const widget = {id, type:'ActionButton', x:0, y:1, data:{label:'Demo'}};
    const client = {
      app:{conditions:{get:()=>({authenticated:true, connected:true})}},
      hostLock:{state:{get:()=>lock}}, connection:{clientId:'unit'},
      deck:{folders:{get:()=>[{id, name:'Home', widgets:[widget]}]}},
      http:{post, get:async()=>({scripts:[{id, name:'Test'}, {id, name:'Input', inputs:[{}]}, {id:'../bad'}]})},
    } as unknown as Client;
    return {client, post, lock, widget};
  }
  it('sends exactly one authenticated short press or standalone script', async () => {
    const {client,post} = setup();
    const items = await catalog(client);
    expect(items.length).toBe(2);
    expect(post).not.toHaveBeenCalled();
    expect(await runQuick(client, items[0])).toBeTrue();
    expect(post).toHaveBeenCalledOnceWith('/api/actions/execute',
      {widgetId:id,folderId:id,triggerType:'onShortPress',clientId:'unit'});
    expect(await runQuick(client, items[1])).toBeTrue();
    expect(post.calls.mostRecent().args[0]).toBe('/api/companion/scripts/'+id+'/run');
  });
  it('only posts a pinned visible button to the dedicated route', async () => {
    const {client,post,lock} = setup();
    const key = 'b/'+id+'/'+id, digest = 'a'.repeat(64);
    expect(await directWidget(client,key,digest)).toBeTrue();
    expect(post).toHaveBeenCalledOnceWith('/api/actions/widget',
      {folderId:id,widgetId:id,clientId:'unit',triggerType:'onShortPress',widgetDigest:digest});
    lock.locked = true;
    expect(await directWidget(client,key,digest)).toBeFalse();
    lock.locked = false;
    expect(await directWidget(client,key,'')).toBeFalse();
    expect(await directWidget(client,'s/'+id,digest)).toBeFalse();
    expect(post.calls.count()).toBe(1);
  });
  it('rejects arbitrary, stale and locked requests', async () => {
    const {client,post,lock,widget} = setup();
    const [pick] = await catalog(client);
    expect(await runQuick(client,{...pick,key:'s/../bad'})).toBeFalse();
    widget.x++;
    expect(await runQuick(client,pick)).toBeFalse();
    lock.locked=true;
    await expectAsync(runQuick(client,pick)).toBeRejected();
    expect(post).not.toHaveBeenCalled();
  });
});
