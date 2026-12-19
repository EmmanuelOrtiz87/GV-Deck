// Node 24. Karma 6 consumes Glob.found and statCache, rimraf 3 uses callbacks.
const modern = require('glob');
const { statSync } = require('node:fs');
const { resolve } = require('node:path');
function legacy(
  pattern: string,
  options: object,
  callback: (error: unknown, files?: string[]) => void,
) {
  modern.glob(pattern, options).then((files: string[]) => callback(null, files), callback);
}
class Glob {
  found: string[];
  statCache: Record<string, unknown> = Object.create(null);
  constructor(pattern: string, options: { cwd?: string }) {
    this.found = modern
      .globSync(pattern, { ...options, windowsPathsNoEscape: process.platform === 'win32' })
      .map((file: string) => file.split(require('node:path').sep).join('/'));
    for (const file of this.found)
      this.statCache[file] = statSync(resolve(options.cwd || '.', file));
  }
}
module.exports = Object.assign(legacy, { Glob, sync: modern.globSync, hasMagic: modern.hasMagic });
