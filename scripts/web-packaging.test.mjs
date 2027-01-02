import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const run = (script, ...args) => spawnSync(process.execPath, [path.join(root, 'scripts', script), ...args], { encoding: 'utf8' });
test('valid client configuration packages safely and rejects overwrite or mismatched project', () => {
  const temp = fs.mkdtempSync(path.join(os.tmpdir(), 'uniflow-web-test-'));
  try {
    const env = path.join(temp, 'client.env');
    const artifact = path.join(temp, 'artifact');
    fs.writeFileSync(env, [
      'FIREBASE_PROJECT_ID=uniflow-dev-9100d',
      'FIREBASE_WEB_AUTH_DOMAIN=uniflow-dev-9100d.firebaseapp.com',
      'UNIFLOW_WEB_ORIGINS=https://uniflow-dev-9100d.web.app',
      'UNIFLOW_FILES_API_URL=https://xcktvpzqjcianiszpfvo.supabase.co/functions/v1/files-api',
      'FIREBASE_WEB_API_KEY=AIza' + 'x'.repeat(35),
      'FIREBASE_WEB_APP_ID=1:971569847695:web:62a0a4e50ad1acf71a7ffa',
    ].join('\n'));
    const result = run('package-web-upload.mjs', env, artifact);
    assert.equal(result.status, 0, result.stderr);
    const config = fs.readFileSync(path.join(artifact, 'public/js/firebase-config.js'), 'utf8');
    assert.match(config, /uniflow-dev-9100d/);
    assert.match(config, /xcktvpzqjcianiszpfvo/);
    assert.equal(JSON.parse(fs.readFileSync(path.join(artifact, 'firebase.json'))).hosting.public, 'public');
    assert.equal(run('hosting-artifact-hashes.mjs', artifact).status, 0);
    assert.notEqual(run('package-web-upload.mjs', env, artifact).status, 0);
    assert.equal(fs.readFileSync(path.join(artifact, 'public/js/firebase-config.js'), 'utf8'), config);
    fs.writeFileSync(env, fs.readFileSync(env, 'utf8').replace('FIREBASE_PROJECT_ID=uniflow-dev-9100d', 'FIREBASE_PROJECT_ID=other'));
    assert.notEqual(run('generate-web-config.mjs', env, path.join(temp, 'wrong.js')).status, 0);
    assert.equal(fs.existsSync(path.join(temp, 'wrong.js')), false);
    const failedArtifact = path.join(temp, 'failed-artifact');
    assert.notEqual(run('package-web-upload.mjs', env, failedArtifact).status, 0);
    assert.equal(fs.existsSync(failedArtifact), false);
    fs.appendFileSync(path.join(artifact, 'public/js/firebase-config.js'), '// changed');
    assert.notEqual(run('hosting-artifact-hashes.mjs', artifact).status, 0);
  } finally {
    fs.rmSync(temp, { recursive: true, force: true });
  }
});
