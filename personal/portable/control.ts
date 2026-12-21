// Node 24+. The QR is read from stdin only. Never put it in argv, a URL or a log.
import { createServer } from 'node:http';
import { connect } from 'node:tls';
import { randomBytes, X509Certificate } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { request } from 'node:https';
import { isIPv4 } from 'node:net';
import { Writable } from 'node:stream';
import { createInterface } from 'node:readline/promises';
import { pathToFileURL } from 'node:url';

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
  accessToken?: string;
  expiresInSeconds?: number;
  success?: boolean;
  sessions?: { name: string; key: string; volume: number; muted?: boolean }[];
  cpu?: number | null;
  ram?: number | null;
  battery?: number | null;
  volume?: number | null;
  muted?: boolean | null;
}
type Body = { id?: string; action?: string; token?: string };
export async function startPanel(
  call: (path: string, body: Body) => Promise<ResponseData>,
  ttl: number,
) {
  const html = readFileSync(new URL('../design/mixer.html', import.meta.url));
  const secret = randomBytes(32).toString('hex');
  let origin = '',
    busy = false,
    closed = false;
  const server = createServer({ maxHeaderSize: 4096, requestTimeout: 5000 }, async (req, res) => {
    res.setHeader('Cache-Control', 'no-store');
    res.setHeader('X-Frame-Options', 'DENY');
    res.setHeader('Referrer-Policy', 'no-referrer');
    res.setHeader('Cross-Origin-Resource-Policy', 'same-origin');
    const deny = (status = 403) => {
      res.writeHead(status);
      res.end();
    };
    if (closed || 'http://' + req.headers.host !== origin) return deny();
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
    if (req.url !== '/mix' || busy) return deny(409);
    busy = true;
    try {
      let action = '';
      for await (const chunk of req) {
        action += chunk;
        if (action.length > 80) return deny(400);
      }
      if (closed || !/^(mixer|(?:mix:[A-F0-9]{64}|volume):(?:100|[0-9]{1,2}))$/.test(action))
        return deny(400);
      const media = (action: string) => call('/api/gv-media', { id: 'media', action });
      if (action !== 'mixer' && !(await media(action)).success) return deny(409);
      const { sessions } = await media('mixer');
      const { cpu, ram, battery, volume, muted } = await call('/api/gv-live', {});
      res.setHeader('Content-Type', 'application/json');
      res.end(JSON.stringify({ sessions, live: { cpu, ram, battery, volume, muted } }));
    } catch {
      deny(503);
    } finally {
      busy = false;
    }
  });
  await new Promise<void>((resolve, reject) =>
    server.once('error', reject).listen(0, '127.0.0.1', resolve),
  );
  const addr = server.address();
  if (!addr || typeof addr === 'string') throw Error('Puerto no disponible');
  origin = 'http://127.0.0.1:' + addr.port;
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
    'Abrí este enlace privado en el navegador local. Cerrá con Ctrl+C o Cerrar.',
    panel.url,
  );
}
export async function connectPanel(raw: string) {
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
            if (text.length > 65536) res.destroy(Error('Respuesta extensa'));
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
  return startPanel(call, Math.min(900, login.expiresInSeconds) * 1000);
}
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href)
  main().catch(() => {
    console.error('No se pudo vincular. Revisá el QR, la red y el certificado.');
    process.exitCode = 1;
  });
