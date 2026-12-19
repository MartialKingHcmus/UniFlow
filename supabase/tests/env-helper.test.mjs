import test from 'node:test';
import assert from 'node:assert/strict';
import { mkdtemp, mkdir, readFile, writeFile, copyFile, rm, stat } from 'node:fs/promises';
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
