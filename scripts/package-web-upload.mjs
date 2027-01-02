#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

try {
  const [input, output, ...extra] = process.argv.slice(2);
  if (!input || !output || extra.length || !path.isAbsolute(input) || !path.isAbsolute(output)) throw Error('Supply absolute input and new output directory');
  const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
  const source = path.join(root, 'web-upload', 'public');
  if (fs.existsSync(output)) throw Error('Output already exists');
  const parent = fs.realpathSync(path.dirname(output));
  const resolved = path.join(parent, path.basename(output));
  const relative = path.relative(root, resolved);
  if (!path.isAbsolute(relative) && !relative.startsWith('..' + path.sep) && relative !== '..' && !relative.startsWith('build' + path.sep)) throw Error('Use a staging directory outside the source tree or under build');
  fs.mkdirSync(resolved);
  fs.cpSync(source, path.join(resolved, 'public'), { recursive: true, errorOnExist: true });
  const config = path.join(resolved, 'public', 'js', 'firebase-config.js');
  fs.unlinkSync(config);
  const result = spawnSync(process.execPath, [path.join(root, 'scripts', 'generate-web-config.mjs'), input, config], { stdio: 'inherit' });
  if (result.status !== 0) throw Error('Configuration generation failed; staging directory is incomplete');
  fs.writeFileSync(path.join(resolved, 'firebase.json'), JSON.stringify({ hosting: { public: 'public', ignore: ['firebase.json', '**/.*', '**/node_modules/**'] } }, null, 2) + '\n', { flag: 'wx' });
  console.log('Web hosting artifact prepared locally. Review and hash it before approval.');
} catch (error) {
  console.error('Packaging failed:', error.message);
  process.exitCode = 1;
}
