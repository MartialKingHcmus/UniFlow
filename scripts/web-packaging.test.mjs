import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { execFileSync, spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const runFrom = (checkout, script, ...args) =>
  spawnSync(process.execPath, [path.join(checkout, 'scripts', script), ...args], { encoding: 'utf8' });
const run = (script, ...args) => runFrom(root, script, ...args);

function writeFixtureConfig(env) {
  fs.writeFileSync(env, [
    'FIREBASE_PROJECT_ID=uniflow-dev-9100d',
    'FIREBASE_WEB_AUTH_DOMAIN=uniflow-dev-9100d.firebaseapp.com',
    'UNIFLOW_WEB_ORIGINS=https://uniflow-dev-9100d.web.app',
    'UNIFLOW_FILES_API_URL=https://xcktvpzqjcianiszpfvo.supabase.co/functions/v1/files-api',
    'FIREBASE_WEB_API_KEY=AIza' + 'x'.repeat(35),
    'FIREBASE_WEB_APP_ID=1:971569847695:web:62a0a4e50ad1acf71a7ffa',
  ].join('\n'));
}

function fixtureCheckout(temp) {
  const checkout = path.join(temp, 'repo');
  const publicDir = path.join(checkout, 'web-upload', 'public');
  fs.mkdirSync(path.join(publicDir, 'js'), { recursive: true });
  fs.mkdirSync(path.join(checkout, 'scripts'));
  for (const script of ['package-web-upload.mjs', 'generate-web-config.mjs', 'hosting-artifact-hashes.mjs']) {
    fs.copyFileSync(path.join(root, 'scripts', script), path.join(checkout, 'scripts', script));
  }
  fs.writeFileSync(path.join(publicDir, 'index.html'), '<title>Fixture</title>');
  fs.writeFileSync(path.join(publicDir, 'js', 'firebase-config.js'), '// placeholder\n');
  fs.writeFileSync(path.join(checkout, '.gitignore'), 'private-service-account.json\n');
  const git = (...args) => execFileSync('git', ['-C', checkout, ...args], { stdio: 'pipe' });
  git('init');
  git('add', '.gitignore', 'web-upload/public');
  git('-c', 'user.name=Fixture', '-c', 'user.email=fixture@example.test', 'commit', '-m', 'Fixture');
  return { checkout, publicDir };
}

test('valid client configuration packages safely and rejects overwrite or mismatched project', () => {
  const temp = fs.mkdtempSync(path.join(os.tmpdir(), 'uniflow-web-test-'));
  try {
    const env = path.join(temp, 'client.env');
    const artifact = path.join(temp, 'artifact');
    writeFixtureConfig(env);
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

test('rejects a linked public root before modifying its target or creating staging', () => {
  const temp = fs.mkdtempSync(path.join(os.tmpdir(), 'uniflow-web-link-'));
  try {
    const { checkout, publicDir } = fixtureCheckout(temp);
    const target = path.join(temp, 'external-public');
    fs.renameSync(publicDir, target);
    fs.symlinkSync(target, publicDir, process.platform === 'win32' ? 'junction' : 'dir');
    const env = path.join(temp, 'client.env');
    const artifact = path.join(temp, 'artifact');
    writeFixtureConfig(env);
    const result = runFrom(checkout, 'package-web-upload.mjs', env, artifact);
    assert.notEqual(result.status, 0);
    assert.match(result.stderr, /Expected a real directory/);
    assert.equal(fs.existsSync(artifact), false);
    assert.equal(fs.readFileSync(path.join(target, 'js', 'firebase-config.js'), 'utf8'), '// placeholder\n');
    fs.unlinkSync(publicDir);
  } finally {
    fs.rmSync(temp, { recursive: true, force: true });
  }
});

test('rejects untracked and ignored files without creating a Hosting artifact', () => {
  const temp = fs.mkdtempSync(path.join(os.tmpdir(), 'uniflow-web-extra-'));
  try {
    const { checkout, publicDir } = fixtureCheckout(temp);
    const env = path.join(temp, 'client.env');
    const artifact = path.join(temp, 'artifact');
    writeFixtureConfig(env);
    for (const name of ['private-service-account.json', 'extra.txt']) {
      const file = path.join(publicDir, name);
      fs.writeFileSync(file, 'fixture-only');
      const result = runFrom(checkout, 'package-web-upload.mjs', env, artifact);
      assert.notEqual(result.status, 0);
      assert.match(result.stderr, /untracked or ignored files/);
      assert.equal(fs.existsSync(artifact), false);
      assert.equal(fs.readFileSync(file, 'utf8'), 'fixture-only');
      fs.unlinkSync(file);
    }
    const index = path.join(publicDir, 'index.html');
    fs.appendFileSync(index, '<!-- local edit -->');
    const result = runFrom(checkout, 'package-web-upload.mjs', env, artifact);
    assert.notEqual(result.status, 0);
    assert.match(result.stderr, /differs from the committed candidate/);
    assert.equal(fs.existsSync(artifact), false);
  } finally {
    fs.rmSync(temp, { recursive: true, force: true });
  }
});
