#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { fileURLToPath } from 'node:url';
import { hashArtifact } from './hosting-artifact-hashes.mjs';

let createdOutput;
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
  hashArtifact(source); // Reject source links before copying or replacing the staged config.
  fs.mkdirSync(resolved);
  createdOutput = resolved;
  fs.cpSync(source, path.join(resolved, 'public'), { recursive: true, errorOnExist: true });
  const config = path.join(resolved, 'public', 'js', 'firebase-config.js');
  fs.unlinkSync(config);
  const result = spawnSync(process.execPath, [path.join(root, 'scripts', 'generate-web-config.mjs'), input, config], { stdio: 'inherit' });
  if (result.status !== 0) throw Error('Configuration generation failed');
  const hostingConfig = JSON.stringify({ hosting: { public: 'public', ignore: ['firebase.json', '**/.*', '**/node_modules/**'] } }, null, 2) + '\n';
  const hashes = hashArtifact(resolved);
  hashes['firebase.json'] = createHash('sha256').update(hostingConfig).digest('hex');
  fs.writeFileSync(path.join(resolved, 'SHA256.json'), JSON.stringify(hashes, null, 2) + '\n', { flag: 'wx' });
  fs.writeFileSync(path.join(resolved, 'firebase.json'), hostingConfig, { flag: 'wx' });
  console.log('Web hosting artifact prepared locally with SHA256.json.');
} catch (error) {
  if (createdOutput) fs.rmSync(createdOutput, { recursive: true, force: true });
  console.error('Packaging failed:', error.message);
  process.exitCode = 1;
}
