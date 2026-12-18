import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';

const jar = resolve(import.meta.dirname, 'out/zxing-3.5.4.jar');
const url = 'https://repo.maven.apache.org/maven2/com/google/zxing/core/3.5.4/core-3.5.4.jar';
const sha = '71de5d89341b5fcf5dd89da7f44e84d825d0e084cdf3ec77c9abe26b0f0ceb13';

async function ensureJar() {
  const cached = existsSync(jar);
  const bytes = cached ? readFileSync(jar) : new Uint8Array(await (await fetch(url)).arrayBuffer());
  if (createHash('sha256').update(bytes).digest('hex') !== sha) throw Error('ZXing 3.5.4 · SHA-256 incorrecto');
  if (!cached) {
    mkdirSync(resolve(import.meta.dirname, 'out'), {recursive:true});
    writeFileSync(jar, bytes, {flag:'wx'});
  }
  return jar;
}
const checked = await ensureJar();
export function qrJar() { return checked; }
export function qrLicense(legal: string) {
  writeFileSync(join(legal,'ZXing.txt'), 'ZXing core 3.5.4 · Copyright ZXing authors · https://github.com/zxing/zxing · Apache License 2.0 (LICENSE)\n');
}
