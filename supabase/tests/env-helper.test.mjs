import test from 'node:test';
import assert from 'node:assert/strict';
import { mkdtemp, mkdir, readFile, writeFile, copyFile, rm, stat, readdir } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { spawnSync } from 'node:child_process';

test('secret preparation refuses another Firebase project and keeps values out of output', async () => {
  const root = await mkdtemp(join(tmpdir(), 'uniflow-supabase-env-'));
  try {
    for (const dir of ['scripts', 'supabase', 'android/app']) await mkdir(join(root, dir), { recursive: true });
    const script = join(root, 'scripts/supabase-env.mjs');
    await copyFile(new URL('../../scripts/supabase-env.mjs', import.meta.url), script);
    await writeFile(join(root, 'android/app/google-services.json'), JSON.stringify({ project_info: { project_id: 'test-project' } }));
    await writeFile(join(root, '.env'), 'GEMINI_API_KEY=synthetic-key-only\nGEMINI_MODEL=test-model\n');
    const credential = { type: 'service_account', project_id: 'wrong-project', client_email: 'test@example.test', private_key: 'synthetic-private-value' };
    const file = join(root, 'service-account.json');
    await writeFile(file, JSON.stringify(credential));
    const mismatch = spawnSync(process.execPath, [script, '--service-account', file], { encoding: 'utf8' });
    assert.notEqual(mismatch.status, 0);
    assert.ok(mismatch.stderr.includes('different projects'));
    assert.ok(!mismatch.stderr.includes(credential.private_key));
    credential.project_id = 'test-project'; await writeFile(file, JSON.stringify(credential));
    const run = spawnSync(process.execPath, [script, '--service-account', file], { encoding: 'utf8' });
    assert.equal(run.status, 0, run.stderr);
    assert.ok(!run.stdout.includes('synthetic-key-only')); assert.ok(!run.stdout.includes(credential.private_key));
    const target = join(root, 'supabase/.env.local'), contents = await readFile(target, 'utf8');
    const encoded = contents.match(/^FIREBASE_SERVICE_ACCOUNT_BASE64=(.*)$/m)[1];
    assert.deepEqual(JSON.parse(Buffer.from(encoded, 'base64').toString()), credential);
    assert.ok(contents.includes('GEMINI_API_KEY=synthetic-key-only'));
    assert.equal((await stat(target)).mode & 0o777, 0o600);
  } finally { await rm(root, { recursive: true, force: true }); }
});

test('explicit private output preserves settings and leaves the workspace file unchanged', async () => {
  const root = await mkdtemp(join(tmpdir(), 'uniflow-supabase-output-'));
  try {
    for (const dir of ['scripts', 'supabase', 'android/app', 'private credentials']) await mkdir(join(root, dir), { recursive: true });
    const script = join(root, 'scripts/supabase-env.mjs');
    await copyFile(new URL('../../scripts/supabase-env.mjs', import.meta.url), script);
    await writeFile(join(root, 'android/app/google-services.json'), JSON.stringify({ project_info: { project_id: 'test-project' } }));
    const credential = { type: 'service_account', project_id: 'test-project', client_email: 'test@example.test', private_key: 'synthetic-private-value' };
    const file = join(root, 'service-account.json');
    await writeFile(file, JSON.stringify(credential));
    const workspace = join(root, 'supabase/.env.local');
    await writeFile(workspace, 'WORKSPACE_SETTING=unchanged\n');
    const output = join(root, 'private credentials/server.env');
    await writeFile(output, 'EXISTING_SERVER_SETTING=preserved\n');
    const run = spawnSync(process.execPath, [script, '--service-account', file, '--output', output], { encoding: 'utf8' });
    assert.equal(run.status, 0, run.stderr);
    assert.equal(await readFile(workspace, 'utf8'), 'WORKSPACE_SETTING=unchanged\n');
    const contents = await readFile(output, 'utf8');
    assert.ok(contents.includes('EXISTING_SERVER_SETTING=preserved'));
    const encoded = contents.match(/^FIREBASE_SERVICE_ACCOUNT_BASE64=(.*)$/m)[1];
    assert.deepEqual(JSON.parse(Buffer.from(encoded, 'base64').toString()), credential);
    for (const sensitive of [credential.private_key, encoded]) assert.ok(!(run.stdout + run.stderr).includes(sensitive));
    assert.equal((await stat(output)).mode & 0o777, 0o600);
    assert.deepEqual((await readdir(join(root, 'private credentials'))).sort(), ['server.env']);
  } finally { await rm(root, { recursive: true, force: true }); }
});

test('Android client JSON is refused without replacing existing secrets', async () => {
  const root = await mkdtemp(join(tmpdir(), 'uniflow-supabase-client-'));
  try {
    for (const dir of ['scripts', 'supabase', 'android/app']) await mkdir(join(root, dir), { recursive: true });
    const script = join(root, 'scripts/supabase-env.mjs');
    await copyFile(new URL('../../scripts/supabase-env.mjs', import.meta.url), script);
    const client = join(root, 'android/app/google-services.json');
    await writeFile(client, JSON.stringify({ project_info: { project_id: 'test-project' }, client: [] }));
    const output = join(root, 'supabase/.env.local');
    await writeFile(output, 'EXISTING_SECRET=synthetic-value\n');
    const run = spawnSync(process.execPath, [script, '--service-account', client], { encoding: 'utf8' });
    assert.notEqual(run.status, 0);
    assert.ok(run.stderr.includes('Expected a Firebase service-account JSON'));
    assert.equal(await readFile(output, 'utf8'), 'EXISTING_SECRET=synthetic-value\n');
  } finally { await rm(root, { recursive: true, force: true }); }
});

test('a filesystem that ignores private permissions is refused before writing credentials', async () => {
  const root = await mkdtemp(join(tmpdir(), 'uniflow-supabase-permissions-'));
  try {
    for (const dir of ['scripts', 'supabase', 'android/app']) await mkdir(join(root, dir), { recursive: true });
    const script = join(root, 'scripts/supabase-env.mjs');
    await copyFile(new URL('../../scripts/supabase-env.mjs', import.meta.url), script);
    await writeFile(join(root, 'android/app/google-services.json'), JSON.stringify({ project_info: { project_id: 'test-project' } }));
    const file = join(root, 'service-account.json');
    await writeFile(file, JSON.stringify({ type: 'service_account', project_id: 'test-project', client_email: 'test@example.test', private_key: 'synthetic-private-value' }));
    const output = join(root, 'supabase/.env.local');
    await writeFile(output, 'EXISTING_SECRET=unchanged\n');
    const preload = join(root, 'insecure-filesystem.mjs');
    await writeFile(preload, `import fs from 'node:fs/promises';
import { syncBuiltinESMExports } from 'node:module';
const originalStat = fs.stat;
fs.stat = async (...args) => {
  const result = await originalStat(...args);
  if (String(args[0]).includes('.env.prepare-')) result.mode = (result.mode & ~0o777) | 0o777;
  return result;
};
fs.writeFile = async () => { throw new Error('Credential write was attempted before checking permissions'); };
syncBuiltinESMExports();
`);
    const run = spawnSync(process.execPath, ['--import', preload, script, '--service-account', file], { encoding: 'utf8' });
    assert.notEqual(run.status, 0);
    assert.ok(run.stderr.includes('no secrets written'));
    assert.ok(!run.stderr.includes('synthetic-private-value'));
    assert.equal(await readFile(output, 'utf8'), 'EXISTING_SECRET=unchanged\n');
    assert.deepEqual(await readdir(join(root, 'supabase')), ['.env.local']);
  } finally { await rm(root, { recursive: true, force: true }); }
});
