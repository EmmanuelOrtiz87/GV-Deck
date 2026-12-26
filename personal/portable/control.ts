// Node 24+. The QR is read from stdin only. Never put it in argv, a URL or a log.
import { createServer as secureServer } from 'node:https';
import { createServer, type RequestListener } from 'node:http';
import { connect } from 'node:tls';
import { createHash, randomBytes, X509Certificate } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { request } from 'node:https';
import { isIPv4 } from 'node:net';
import { Writable } from 'node:stream';
import { createInterface } from 'node:readline/promises';
import { pathToFileURL } from 'node:url';

export function panelTLS(env: NodeJS.ProcessEnv) {
  const address = env.GV_PANEL_IP;
  if (!address) return undefined;
  if (
    !isIPv4(address) ||
    !/^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/.test(address) ||
    !env.GV_PANEL_CERT ||
    !env.GV_PANEL_KEY
  )
    throw Error('Se requiere IP privada, certificado y clave');
  const cert = readFileSync(env.GV_PANEL_CERT);
  const leaf = new X509Certificate(cert);
  if (
    !leaf.checkIP(address) ||
    Date.parse(leaf.validTo) <= Date.now() ||
    Date.parse(leaf.validFrom) > Date.now()
  )
    throw Error('Certificado inválido para esta dirección');
  return { address, cert, key: readFileSync(env.GV_PANEL_KEY) };
}
export async function setLight(
  url: string,
  token: string,
  entity: string,
  on: boolean,
  post = fetch,
) {
  const base = new URL(url);
  if (
    base.protocol !== 'https:' ||
    base.username ||
    base.password ||
    base.href !== base.origin + '/' ||
    !token ||
    !/^light\.[a-z0-9_]+$/.test(entity)
  )
    throw Error('Luz no válida');
  const r = await post(base.origin + '/api/services/light/' + (on ? 'turn_on' : 'turn_off'), {
    method: 'POST',
    headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' },
    body: JSON.stringify({ entity_id: entity }),
    redirect: 'error',
    signal: AbortSignal.timeout(3000),
  });
  if (!r.ok) throw Error('Luz no confirmada');
}

export async function homeState(url: string, token: string, entity: string, requestState = fetch) {
  const base = new URL(url);
  if (
    base.protocol !== 'https:' ||
    base.username ||
    base.password ||
    base.href !== base.origin + '/' ||
    !token ||
    !/^([a-z_]+)\.[a-z0-9_]+$/.test(entity)
  )
    throw Error('Configuración inválida');
  const r = await requestState(base.origin + '/api/states/' + entity, {
    headers: { Authorization: 'Bearer ' + token },
    redirect: 'error',
    signal: AbortSignal.timeout(2500),
  });
  if (!r.ok) throw Error('Entidad no disponible');
  const { state } = (await r.json()) as { state: unknown };
  if (typeof state !== 'string' || state.length > 80) throw Error('Estado inválido');
  return state;
}

export function obsState(
  password: string,
  open = () => new WebSocket('ws://127.0.0.1:4455'),
  scene?: string,
) {
  return new Promise<string>((resolve, reject) => {
    const ws = open(),
      requestId = randomBytes(12).toString('hex');
    let phase = 0;
    function end(state?: string) {
      clearTimeout(timer);
      ws.onclose = null;
      ws.onerror = null;
      ws.onmessage = null;
      ws.close();
      if (state) resolve(state);
      else reject(Error('OBS no disponible'));
    }
    const timer = setTimeout(() => end(), 2500);
    ws.onclose = ws.onerror = () => end();
    ws.onmessage = (event) => {
      try {
        const { op, d } = JSON.parse(event.data);
        if (phase === 0 && op === 0) {
          const auth = d.authentication;
          const hash = (v: string) => createHash('sha256').update(v).digest('base64');
          if (auth && (!password || !auth.salt || !auth.challenge)) return end();
          phase = 1;
          ws.send(
            JSON.stringify({
              op: 1,
              d: {
                rpcVersion: 1,
                eventSubscriptions: 0,
                authentication: auth
                  ? hash(hash(password + auth.salt) + auth.challenge)
                  : undefined,
              },
            }),
          );
        } else if (phase === 1 && op === 2) {
          phase = 2;
          ws.send(
            JSON.stringify({
              op: 6,
              d: {
                requestType: scene ? 'SetCurrentProgramScene' : 'GetRecordStatus',
                requestId,
                ...(scene ? { requestData: { sceneName: scene } } : {}),
              },
            }),
          );
        } else if (
          phase === 2 &&
          op === 7 &&
          d.requestId === requestId &&
          d.requestStatus.result === true &&
          (scene || typeof d.responseData.outputActive === 'boolean')
        ) {
          end(
            scene
              ? 'Escena seleccionada'
              : !d.responseData.outputActive
                ? 'Sin grabar'
                : d.responseData.outputPaused
                  ? 'En pausa'
                  : 'Grabando',
          );
        } else end();
      } catch {
        end();
      }
    };
  });
}

async function integrations() {
  const env = process.env;
  const reads: Promise<string>[] = [];
  if (env.GV_OBS === '1')
    reads.push(
      obsState(env.GV_OBS_PASSWORD || '').then(
        (s) => 'OBS · ' + s,
        () => 'OBS · Sin conexión',
      ),
    );
  if (env.GV_HA_ENTITY)
    reads.push(
      homeState(env.GV_HA_ORIGIN || '', env.GV_HA_TOKEN || '', env.GV_HA_ENTITY).then(
        (s) => env.GV_HA_ENTITY + ' · ' + s,
        () => 'Home Assistant · Sin conexión',
      ),
    );
  return Promise.all(reads);
}
export function parsePair(raw: string) {
  const [kind, origin = '', expiry = '', token = '', pin = '', ...extra] = raw.split('|');
  const host = /^https:\/\/([\d.]+):8294$/.exec(origin)?.[1];
  const left = Number(expiry) * 1000 - Date.now();
  if (
    extra.length ||
    !host ||
    !isIPv4(host) ||
    !/^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.|127\.0\.0\.1$)/.test(host) ||
    kind !== (host === '127.0.0.1' ? 'GVUSB' : 'GVD2') ||
    !/^\d{10}$/.test(expiry) ||
    left <= 0 ||
    left > 960000 ||
    !/^\d{6}$/.test(token) ||
    !/^[A-Za-z0-9+/]{43}=$/.test(pin)
  )
    throw Error('QR inválido o vencido');
  return { host, pin, token };
}

// No application data is sent on this certificate-only connection.
async function certificate(host: string, pin: string) {
  return new Promise<Buffer>((resolve, reject) => {
    const socket = connect(
      { host, port: 8294, rejectUnauthorized: false, minVersion: 'TLSv1.2' },
      () => {
        const cert = socket.getPeerX509Certificate();
        socket.destroy();
        if (
          !cert ||
          !cert.checkIP('127.0.0.1') ||
          Buffer.from(cert.fingerprint256.replaceAll(':', ''), 'hex').toString('base64') !== pin
        )
          return reject(Error('Certificado diferente'));
        resolve(cert.raw);
      },
    );
    socket.setTimeout(5000, () => socket.destroy(Error('Tiempo agotado')));
    socket.on('error', reject);
  });
}

interface ResponseData {
  bands?: number[];
  forecast?: { place: string; degrees: number; code: number; wind: number };
  available?: boolean;
  key?: string;
  playing?: boolean;
  title?: string;
  artist?: string;
  cover?: string;
  app?: string;
  media?: string;
  folder?: string;
  client?: string;
  art?: Record<string, string>;
  entries?: {
    key: string;
    digest: string;
    label: string;
    artwork?: { Title: string; ActionTitle?: string; Icon?: string };
    window?: string;
    columns: number;
    rows: number;
    x: number;
    y: number;
    width: number;
    height: number;
  }[];
  accessToken?: string;
  expiresInSeconds?: number;
  success?: boolean;
  sessions?: { name: string; key: string; volume: number; muted?: boolean }[];
  cpu?: number | null;
  disk?: number | null;
  rxMbps?: number | null;
  txMbps?: number | null;
  gpu?: number | null;
  gpuC?: number | null;
  otherDisk?: number | null;
  ram?: number | null;
  battery?: number | null;
  volume?: number | null;
  muted?: boolean | null;
}
type Body = { [key: string]: unknown; id?: string; action?: string; token?: string };
export async function startPanel(
  call: (path: string, body: Body) => Promise<ResponseData>,
  ttl: number,
  port = 0,
  tls?: ReturnType<typeof panelTLS>,
) {
  const html = readFileSync(new URL('../design/mixer.html', import.meta.url));
  let boardBusy = false;
  const folders = new Map<string, string>(),
    refs = new Map<string, Body>();
  const secret = randomBytes(32).toString('hex');
  let origin = '',
    busy = false,
    closed = false;
  const scheme = tls ? 'https://' : 'http://',
    address = tls?.address || '127.0.0.1';
  const controls: Record<string, string> = {};
  const env = process.env,
    scene = env.GV_OBS_SCENE,
    light = env.GV_HA_ENTITY;
  if (env.GV_OBS === '1' && scene && scene.length <= 100)
    controls.scene = 'OBS · Cambiar a ' + scene;
  if (env.GV_HA_LIGHT_CONTROL === '1' && light && /^light[.][a-z0-9_]+$/.test(light)) {
    controls.on = 'Encender ' + light;
    controls.off = 'Apagar ' + light;
  }
  const handler: RequestListener = async (req, res) => {
    res.setHeader('Cache-Control', 'no-store');
    res.setHeader('X-Frame-Options', 'DENY');
    res.setHeader('Referrer-Policy', 'no-referrer');
    res.setHeader('Cross-Origin-Resource-Policy', 'same-origin');
    const deny = (status = 403) => {
      res.writeHead(status);
      res.end();
    };
    if (closed || scheme + req.headers.host !== origin) return deny();
    if (req.method === 'GET' && req.url === '/manifest.webmanifest') {
      res.setHeader('Content-Type', 'application/manifest+json');
      return res.end(
        JSON.stringify({
          name: 'GV Deck Control',
          short_name: 'GV Deck',
          start_url: '/',
          display: 'standalone',
          theme_color: '#0b0e1c',
          background_color: '#0b0e1c',
          icons: [{ src: '/icon.svg', sizes: 'any', type: 'image/svg+xml' }],
        }),
      );
    }
    if (req.method === 'GET' && req.url === '/icon.svg') {
      res.setHeader('Content-Type', 'image/svg+xml');
      return res.end(
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512"><rect width="512" height="512" fill="#10182b"/><path fill="#74edda" d="M80 80h150v150H80zM282 80h150v150H282zM80 282h150v150H80zM282 282h150v150H282z"/></svg>',
      );
    }
    if (req.method === 'GET' && req.url === '/') {
      res.setHeader('Content-Type', 'text/html; charset=utf-8');
      return res.end(html);
    }
    if (
      req.method !== 'POST' ||
      req.headers.origin !== origin ||
      req.headers.authorization !== 'Bearer ' + secret
    )
      return deny();
    if (req.url === '/close') {
      res.end();
      stop();
      return;
    }
    if (req.url === '/board') {
      if (boardBusy) return deny(409);
      boardBusy = true;
      try {
        let data = '';
        for await (const chunk of req) {
          data += chunk;
          if (data.length > 128) return deny(400);
        }
        if (closed) return deny();
        const { folder, press } = JSON.parse(data);
        res.setHeader('Content-Type', 'application/json');
        if (press !== undefined) {
          const body = refs.get(press);
          if (!body) return deny(409);
          refs.clear();
          const result = await call('/api/actions/widget', body);
          if (!result.success) return deny(409);
          return res.end('{"success":true}');
        }
        if (folder !== undefined && !folders.has(folder)) return deny(400);
        refs.clear();
        const board = await call('/api/gv-board', { folder, manual: true, artwork: true });
        if (!board.folder || !board.client || !board.entries || closed) return deny(409);
        folders.clear();
        const buttons = [];
        let columns = 1,
          rows = 1;
        for (const e of board.entries) {
          const [, group, widgetId] = e.key.split('/');
          if (!group || !widgetId) continue;
          folders.set(group, e.label.split(' · ')[0]);
          if (group !== board.folder) continue;
          columns = Math.max(columns, e.columns || 0, e.x + e.width);
          rows = Math.max(rows, e.rows || 0, e.y + e.height);
          const ref = randomBytes(16).toString('hex');
          const name = e.artwork?.Title?.trim() || e.artwork?.ActionTitle;
          const title = name || e.label;
          const image = e.artwork?.Icon ? board.art?.[e.artwork.Icon] : undefined;
          const icon =
            image && /^(iVBOR|[/]9j[/]|UklGR)[a-zA-Z0-9+/=]+$/.test(image) ? image : undefined;
          const blocked = e.window === 'close' || !name || !/^[a-f0-9]{64}$/.test(e.digest);
          if (!blocked)
            refs.set(ref, {
              folderId: group,
              widgetId,
              widgetDigest: e.digest,
              triggerType: 'onShortPress',
              clientId: board.client,
            });
          buttons.push({
            icon,
            title,
            ref,
            blocked,
            x: e.x,
            y: e.y,
            width: e.width,
            height: e.height,
          });
        }
        return res.end(
          JSON.stringify({ folder: board.folder, folders: [...folders], buttons, columns, rows }),
        );
      } catch {
        return deny(503);
      } finally {
        boardBusy = false;
      }
    }
    if (req.url !== '/mix' || busy) return deny(409);
    busy = true;
    try {
      req.setEncoding('utf8');
      let action = '';
      for await (const chunk of req) {
        action += chunk;
        if (action.length > 80) return deny(400);
      }
      if (!closed && Object.hasOwn(controls, action)) {
        if (action === 'scene') await obsState(env.GV_OBS_PASSWORD || '', undefined, scene);
        else await setLight(env.GV_HA_ORIGIN || '', env.GV_HA_TOKEN || '', light!, action === 'on');
        action = 'mixer';
      }
      if (
        !closed &&
        /^(?:spectrum|weather:[\p{L} .'-]{2,48}|(?:ytm:)?(?:info|(?:play|pause|previous|next):[A-F0-9]{64}))$/u.test(
          action,
        )
      ) {
        const { available, key, playing, title, artist, cover, forecast, bands, success } =
          await call('/api/gv-media', { id: 'media', action });
        res.setHeader('Content-Type', 'application/json');
        res.end(
          JSON.stringify({
            available,
            key,
            playing,
            title,
            artist,
            cover,
            forecast,
            bands,
            success,
          }),
        );
        return;
      }
      if (closed || !/^(mixer|(?:mix:[A-F0-9]{64}|volume):(?:100|[0-9]{1,2}))$/.test(action))
        return deny(400);
      const media = (action: string) => call('/api/gv-media', { id: 'media', action });
      if (action !== 'mixer' && !(await media(action)).success) return deny(409);
      const { sessions } = await media('mixer');
      const {
        cpu,
        disk,
        rxMbps,
        txMbps,
        gpu,
        gpuC,
        otherDisk,
        ram,
        battery,
        volume,
        muted,
        app,
        media: mediaState,
      } = await call('/api/gv-live', {});
      res.setHeader('Content-Type', 'application/json');
      res.end(
        JSON.stringify({
          sessions,
          services: await integrations(),
          controls,
          live: {
            cpu,
            ram,
            disk,
            rxMbps,
            txMbps,
            gpu,
            gpuC,
            otherDisk,
            battery,
            volume,
            muted,
            app,
            media: mediaState?.slice(0, 1),
          },
        }),
      );
    } catch {
      deny(503);
    } finally {
      busy = false;
    }
  };
  const options = { maxHeaderSize: 4096, requestTimeout: 5000 };
  const server = tls
    ? secureServer({ ...options, cert: tls.cert, key: tls.key, minVersion: 'TLSv1.2' }, handler)
    : createServer(options, handler);
  await new Promise<void>((resolve, reject) =>
    server.once('error', reject).listen(port, address, resolve),
  );
  const addr = server.address();
  if (!addr || typeof addr === 'string') throw Error('Puerto no disponible');
  origin = scheme + address + ':' + addr.port;
  const timer = setTimeout(stop, ttl);
  function stop() {
    closed = true;
    clearTimeout(timer);
    server.close();
    server.closeIdleConnections();
  }
  return { url: origin + '/#' + secret, stop };
}
async function main() {
  process.stdout.write('Pegá el contenido de un QR nuevo de GV Deck y pulsá Enter. ');
  const reader = createInterface({
    input: process.stdin,
    terminal: !!process.stdin.isTTY,
    output: new Writable({
      write(_data, _encoding, done) {
        done();
      },
    }),
  });
  reader.on('SIGINT', () => reader.close());
  const raw = await reader.question('');
  reader.close();
  process.stdout.write('\n');
  const panel = await connectPanel(raw.trim());
  console.log(
    'Abrí este enlace privado en un navegador de confianza. Cerrá con Ctrl+C o Cerrar.',
    panel.url,
  );
}
export async function connectPanel(raw: string) {
  const tls = panelTLS(process.env);
  const port = Number(process.env.GV_PANEL_PORT || 0);
  if (port !== 0 && (!Number.isInteger(port) || port < 1024 || port > 65535))
    throw Error('Puerto inválido');
  const { host, pin, token } = parsePair(raw);
  const ca = new X509Certificate(await certificate(host, pin)).toString();
  let bearer = '';
  function call(path: string, body: Body): Promise<ResponseData> {
    return new Promise((resolve, reject) => {
      const r = request(
        {
          host,
          port: 8294,
          path,
          ca,
          // Windows can issue the pinned leaf from a private CA. Trust only that
          // exact leaf as a partial chain, with validity and identity checks intact.
          allowPartialTrustChain: true,
          agent: false,
          method: 'POST',
          minVersion: 'TLSv1.2',
          checkServerIdentity: (_, cert) =>
            cert.raw.equals(new X509Certificate(ca).raw)
              ? undefined
              : Error('Certificado diferente'),
          headers: {
            'Content-Type': 'application/json',
            ...(bearer ? { Authorization: 'Bearer ' + bearer } : {}),
          },
        },
        (res) => {
          let text = '';
          res.setEncoding('utf8');
          res.on('data', (s) => {
            text += s;
            if (path === '/api/gv-board' && text.includes('\n')) {
              try {
                if (res.statusCode !== 200 || text.length > 1500000) throw Error();
                resolve(JSON.parse(text.split('\n')[0]));
              } catch (e) {
                reject(e);
              }
              res.destroy();
              return;
            }
            if (text.length > (path === '/api/gv-board' ? 1500000 : 65536))
              res.destroy(Error('Respuesta extensa'));
          });
          res.on('error', reject);
          res.on('end', () => {
            try {
              if (res.statusCode !== 200) throw Error('Acceso rechazado');
              resolve(JSON.parse(text));
            } catch (e) {
              reject(e);
            }
          });
        },
      );
      r.setTimeout(7000, () => r.destroy(Error('Tiempo agotado')));
      r.on('error', reject);
      r.end(JSON.stringify(body));
    });
  }
  const login = await call('/api/auth/device-enrollment/redeem', { token });
  if (!login.accessToken || !login.expiresInSeconds || !(login.expiresInSeconds > 0))
    throw Error('Vinculación rechazada');
  bearer = login.accessToken;
  return startPanel(call, Math.min(900, login.expiresInSeconds) * 1000, port, tls);
}
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href)
  main().catch(() => {
    console.error('No se pudo vincular. Revisá el QR, la red y el certificado.');
    process.exitCode = 1;
  });
