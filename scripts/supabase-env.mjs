import { readFile, writeFile, chmod, mkdir, mkdtemp, stat, rename, rm } from 'node:fs/promises';
import { resolve, dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const args = process.argv.slice(2);
if (![2, 4].includes(args.length) || args[0] !== '--service-account' ||
    (args.length === 4 && args[2] !== '--output')) {
  console.error('Usage: node scripts/supabase-env.mjs --service-account /path/to/service-account.json [--output /private/path/secrets.env]');
  process.exit(1);
}
const root = new URL('../', import.meta.url);
const target = args.length === 4 ? resolve(args[3]) : fileURLToPath(new URL('supabase/.env.local', root));
// Never echo credential contents, even on parse errors.
let account;
try { account = JSON.parse(await readFile(resolve(args[1]), 'utf8')); }
catch { throw new Error('Cannot read Firebase service-account JSON; contents hidden'); }
if (account.type !== 'service_account' || !account.project_id || !account.client_email || !account.private_key) {
  throw new Error('Expected a Firebase service-account JSON; contents hidden');
}
const android = JSON.parse(await readFile(new URL('android/app/google-services.json', root), 'utf8'));
if (android.project_info.project_id !== account.project_id) throw new Error('Firebase service account and Android JSON belong to different projects');
let previous = '';
try { previous = await readFile(target, 'utf8'); } catch (error) { if (error.code !== 'ENOENT') throw error; }
const entries = new Map(previous.split(/\r?\n/).filter(line => /^[A-Z_]+=/.test(line)).map(line => {
  const split = line.indexOf('='); return [line.slice(0, split), line.slice(split + 1)];
}));
entries.set('FIREBASE_SERVICE_ACCOUNT_BASE64', Buffer.from(JSON.stringify(account)).toString('base64'));
let ai = '';
try { ai = await readFile(new URL('.env', root), 'utf8'); } catch (error) { if (error.code !== 'ENOENT') throw error; }
for (const name of ['GEMINI_API_KEY', 'GEMINI_MODEL']) {
  const value = ai.match(new RegExp(`^${name}=(.*)$`, 'm'))?.[1].trim().replace(/^['"]|['"]$/g, '');
  if (value) {
    if (!/^[A-Za-z0-9_.:-]+$/.test(value)) throw new Error(`Invalid ${name} format; value hidden`);
    entries.set(name, value);
  }
}
await mkdir(dirname(target), { recursive: true, mode: 0o700 });
const staging = await mkdtemp(join(dirname(target), '.env.prepare-'));
try {
  // Check the filesystem before writing secrets: some mounted drives ignore chmod.
  await chmod(staging, 0o700);
  if (((await stat(staging)).mode & 0o777) !== 0o700) {
    throw new Error('Destination filesystem cannot enforce private permissions. Use --output in a private home directory; no secrets written');
  }
  const temporary = join(staging, 'secrets.env');
  await writeFile(temporary, [...entries].map(([name, value]) => `${name}=${value}`).join('\n') + '\n', { mode: 0o600 });
  await chmod(temporary, 0o600);
  if (((await stat(temporary)).mode & 0o777) !== 0o600) {
    throw new Error('Cannot enforce mode 0600. Use --output in a private home directory');
  }
  await rename(temporary, target);
} finally {
  await rm(staging, { recursive: true, force: true });
}
console.log(`Prepared ${target}. Values hidden. No Cloud changes.`);
