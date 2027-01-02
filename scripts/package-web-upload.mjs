#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync, spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { fileURLToPath } from 'node:url';
import { hashArtifact } from './hosting-artifact-hashes.mjs';

const publicPath = 'web-upload/public';
const placeholder = 'js/firebase-config.js';

function requireDirectory(dir) {
  if (!fs.lstatSync(dir).isDirectory() || fs.realpathSync(dir) !== dir) {
    throw Error('Expected a real directory: ' + path.basename(dir));
  }
}

function committedPublicFiles(root) {
  requireDirectory(path.join(root, 'web-upload'));
  requireDirectory(path.join(root, publicPath));
  const git = (...args) => execFileSync('git', ['-C', root, ...args], { stdio: ['ignore', 'pipe', 'pipe'] });
  const head = git('rev-parse', '--verify', 'HEAD').toString().trim();
  if (git('ls-files', '--others', '-z', '--', publicPath).length) {
    throw Error('Web source contains untracked or ignored files');
  }
  if (git('diff', '--name-only', '-z', head, '--', publicPath).length) {
    throw Error('Web source differs from the committed candidate');
  }
  const tree = git('ls-tree', '-r', '-z', head, '--', publicPath).toString('utf8');
  const files = tree.split('\0').filter(Boolean).map(entry => {
    const match = /^(100644|100755) blob ([a-f0-9]+)\tweb-upload\/public\/(.+)$/u.exec(entry);
    if (!match) throw Error('Web source must contain regular committed files');
    const [, , oid, relative] = match;
    if (relative.split('/').some(part => !part || part === '.' || part === '..' || /[\\:]/u.test(part))) {
      throw Error('Invalid path in committed web source');
    }
    return { relative, oid };
  });
  if (!files.some(file => file.relative === placeholder)) throw Error('Committed web placeholder is missing');
  return { head, git, files };
}

let createdOutput;
try {
  const [input, output, ...extra] = process.argv.slice(2);
  if (!input || !output || extra.length || !path.isAbsolute(input) || !path.isAbsolute(output)) throw Error('Supply absolute input and new output directory');
  const root = fs.realpathSync(path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..'));
  if (fs.existsSync(output)) throw Error('Output already exists');
  const parent = fs.realpathSync(path.dirname(output));
  const resolved = path.join(parent, path.basename(output));
  const relative = path.relative(root, resolved);
  if (!path.isAbsolute(relative) && !relative.startsWith('..' + path.sep) && relative !== '..' && !relative.startsWith('build' + path.sep)) throw Error('Use a staging directory outside the source tree or under build');
  const { head, git, files } = committedPublicFiles(root);
  fs.mkdirSync(resolved, { mode: 0o700 });
  createdOutput = resolved;
  const publicDir = path.join(resolved, 'public');
  fs.mkdirSync(publicDir);
  for (const { relative: file, oid } of files) {
    if (file === placeholder) continue;
    const target = path.join(publicDir, file);
    fs.mkdirSync(path.dirname(target), { recursive: true });
    fs.writeFileSync(target, git('cat-file', 'blob', oid), { flag: 'wx' });
  }
  const config = path.join(publicDir, placeholder);
  fs.mkdirSync(path.dirname(config), { recursive: true });
  requireDirectory(publicDir);
  requireDirectory(path.dirname(config));
  const result = spawnSync(process.execPath, [path.join(root, 'scripts', 'generate-web-config.mjs'), input, config], { stdio: 'inherit' });
  if (result.status !== 0) throw Error('Configuration generation failed');
  const hostingConfig = JSON.stringify({ hosting: { public: 'public', ignore: ['firebase.json', '**/.*', '**/node_modules/**'] } }, null, 2) + '\n';
  const hashes = hashArtifact(resolved);
  hashes['firebase.json'] = createHash('sha256').update(hostingConfig).digest('hex');
  fs.writeFileSync(path.join(resolved, 'SHA256.json'), JSON.stringify(hashes, null, 2) + '\n', { flag: 'wx' });
  fs.writeFileSync(path.join(resolved, 'firebase.json'), hostingConfig, { flag: 'wx' });
  console.log('Web hosting artifact prepared locally from ' + head + ' with SHA256.json.');
} catch (error) {
  if (createdOutput) fs.rmSync(createdOutput, { recursive: true, force: true });
  console.error('Packaging failed:', error.message);
  process.exitCode = 1;
}
