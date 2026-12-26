import { createServer } from 'node:http';
import { randomBytes } from 'node:crypto';
import { readFileSync, writeFileSync, appendFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { join } from 'node:path';
import { isIPv4 } from 'node:net';
const qr = createRequire(import.meta.url)('qrcode');
const [address, peer] = process.argv.slice(2);
const local = (ip: string) => isIPv4(ip) && /^(192\.168\.|10\.|172\.(1[6-9]|2\d|3[01])\.)/.test(ip);
if (!local(address) || !local(peer) || address === peer) throw Error('Solo equipo y cliente LAN');
const id = randomBytes(16).toString('hex');
const route = '/' + id;
const root = process.cwd();
const log = join(root, 'events-' + id.slice(0, 5) + '.txt');
function report(event: string) {
  appendFileSync(log, new Date().toISOString() + ' ' + event + '\n');
}
import { createHash } from 'node:crypto';
const file =
  process.argv[5] === '--rc2'
    ? 'GV-Deck-2.7-RC2.apk'
    : process.argv[5] === '--rc'
      ? 'GV-Deck-2.7-RC1.apk'
      : process.argv[5] === '--replica'
        ? 'GV-Deck-2.7-Replica.apk'
        : 'GV-Deck-2.7-Prueba.apk';
if (!readFileSync(join(root, 'lab-only.flag'), 'utf8').includes('full-lab'))
  throw Error('Solo laboratorio');
const bytes = readFileSync(join(root, file));
if (createHash('sha256').update(bytes).digest('hex') !== process.argv[4]?.toLowerCase())
  throw Error('APK inesperada');
let origin = '';
const server = createServer((req, res) => {
  res.setHeader('Cache-Control', 'no-store');
  if (
    req.socket.remoteAddress !== peer ||
    'http://' + req.headers.host !== origin ||
    req.url !== route + '/' + file ||
    !['HEAD', 'GET'].includes(req.method || '')
  ) {
    res.writeHead(404);
    res.end();
    return;
  }
  res.writeHead(200, {
    'Content-Type': 'application/vnd.android.package-archive',
    'Content-Disposition': 'attachment; filename="' + file + '"',
    'Content-Length': bytes.length,
    'X-Content-Type-Options': 'nosniff',
  });
  if (req.method === 'HEAD') {
    res.end();
    return;
  }
  report('inicio');
  res.on('finish', () => report('enviada'));
  res.end(bytes);
});
server.listen(0, address, async () => {
  const addr = server.address();
  if (!addr || typeof addr === 'string') throw Error('No disponible');
  origin = 'http://' + address + ':' + addr.port;
  const url = origin + route + '/' + file;
  await qr.toFile(join(root, 'qr-r2.png'), url, { width: 320, margin: 4 });
  writeFileSync(join(root, 'lab-ready.txt'), url + '\n' + log + '\n' + process.pid);
  report('abierto');
  const stop = () => {
    report('cerrado');
    server.close();
    server.closeAllConnections();
    clearInterval(watch);
    clearTimeout(timeout);
  };
  const timeout = setTimeout(stop, 15 * 60 * 1000);
  const watch = setInterval(() => {
    try {
      if (readFileSync(join(root, 'lab-stop.txt'), 'utf8').trim() === id) stop();
    } catch (e) {
      if ((e as NodeJS.ErrnoException).code !== 'ENOENT') throw e;
    }
  }, 1000);
});
