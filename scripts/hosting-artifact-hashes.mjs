import fs from 'node:fs';
import path from 'node:path';
import { createHash } from 'node:crypto';
import { pathToFileURL } from 'node:url';

export function hashArtifact(root, directory = root) {
  if (!fs.lstatSync(directory).isDirectory()) throw Error('Artifact directory cannot be a link');
  const files = Object.create(null);
  for (const entry of fs.readdirSync(directory, { withFileTypes: true })) {
    const file = path.join(directory, entry.name);
    const relative = path.relative(root, file).split(path.sep).join('/');
    if (relative === 'SHA256.json' && entry.isFile()) continue;
    if (entry.isDirectory()) Object.assign(files, hashArtifact(root, file));
    else if (entry.isFile()) files[relative] = createHash('sha256').update(fs.readFileSync(file)).digest('hex');
    else throw Error('Unexpected artifact entry: ' + relative);
  }
  return files;
}

if (process.argv[1] && pathToFileURL(process.argv[1]).href === import.meta.url) {
  try {
    const root = process.argv[2];
    if (!root || !path.isAbsolute(root) || process.argv.length !== 3) throw Error('Supply an absolute artifact path');
    const actual = hashArtifact(root);
    const manifest = path.join(root, 'SHA256.json');
    if (!fs.lstatSync(manifest).isFile()) throw Error('Manifest must be a regular file');
    const expected = JSON.parse(fs.readFileSync(manifest, 'utf8'));
    if (!actual['firebase.json'] || !actual['public/js/firebase-config.js'] ||
        Object.keys(actual).length !== Object.keys(expected).length ||
        !Object.entries(actual).every(([file, hash]) => Object.hasOwn(expected, file) && expected[file] === hash)) {
      throw Error('Artifact files differ from SHA256.json');
    }
    console.log('Hosting artifact verified:', Object.keys(actual).length, 'files');
  } catch (error) {
    console.error('Verification failed:', error.message);
    process.exitCode = 1;
  }
}
