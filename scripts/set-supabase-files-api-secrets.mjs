#!/usr/bin/env node
// Dry-run by default. --apply is only for a separately approved manifest.
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { createHash, createPrivateKey } from 'node:crypto';
import { execFileSync, spawnSync } from 'node:child_process';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const PROJECT = 'uniflow-dev-9100d';
const REF = 'xcktvpzqjcianiszpfvo';
const EMAIL = 'uniflow-edge-backend@uniflow-dev-9100d.iam.gserviceaccount.com';
function fail(code) { throw new Error(code); }
export function parseArgs(argv) {
  const args = {};
  const values = ['service-account', 'project-ref', 'firebase-project', 'web-origins', 'cron-secret-file', 'approved-sha'];
  for (let i = 0; i < argv.length; i++) {
    const key = argv[i].replace(/^--/, '');
    if (argv[i] !== '--' + key || key in args) fail('INVALID_OR_DUPLICATE_FLAG');
    if (['apply', 'dry-run'].includes(key)) args[key] = true;
    else if (values.includes(key) && argv[i + 1] && !argv[i + 1].startsWith('--')) args[key] = argv[++i];
    else fail('UNKNOWN_OR_MISSING_FLAG');
  }
  if (args.apply && args['dry-run']) fail('CONFLICTING_MODE');
  if (args['project-ref'] !== REF || args['firebase-project'] !== PROJECT) fail('TARGET_MISMATCH');
  return args;
}
function inside(root, file) {
  const rel = path.relative(root, file);
  return rel === '' || (!rel.startsWith('..' + path.sep) && rel !== '..' && !path.isAbsolute(rel));
}
export function externalFile(file, roots = [ROOT]) {
  if (!file || !path.isAbsolute(file)) fail('ABSOLUTE_EXTERNAL_PATH_REQUIRED');
  const real = fs.realpathSync(file);
  if (!fs.statSync(real).isFile() || roots.some(root => inside(root, real))) fail('REPOSITORY_CREDENTIAL_FORBIDDEN');
  return real;
}
function currentSid() {
  const text = execFileSync('whoami.exe', ['/user', '/fo', 'csv', '/nh'], { encoding: 'utf8', stdio: ['ignore','pipe','pipe'] });
  const sid = text.match(/S-1-(?:\d+-)*\d+/)?.[0];
  if (!sid) fail('CURRENT_SID_UNAVAILABLE');
  return sid;
}
export function checkPrivateAcl(file) {
  if (process.platform !== 'win32') {
    if ((fs.statSync(file).mode & 0o077) !== 0) fail('INPUT_ACL_TOO_BROAD');
    return;
  }
  const script = "$ErrorActionPreference='Stop'; $a=Get-Acl -LiteralPath $env:UNIFLOW_ACL_FILE; @($a.Access | ForEach-Object { @{sid=$_.IdentityReference.Translate([System.Security.Principal.SecurityIdentifier]).Value;type=[int]$_.AccessControlType;rights=[int]$_.FileSystemRights} }) | ConvertTo-Json -Compress";
  const result = execFileSync('powershell.exe', ['-NoProfile','-Command',script], {
    encoding:'utf8', env:{...process.env,UNIFLOW_ACL_FILE:file}, stdio:['ignore','pipe','pipe'],
  });
  const rules = JSON.parse(result);
  const allowed = new Set([currentSid(), 'S-1-5-18', 'S-1-5-32-544']);
  if ([].concat(rules).some(rule => rule.type === 0 && rule.rights !== 0 && !allowed.has(rule.sid))) fail('INPUT_ACL_TOO_BROAD');
}
export function validateOrigins(raw) {
  if (!raw || /[\r\n\0]/.test(raw)) fail('INVALID_ORIGINS');
  return [...new Set(raw.split(',').map(value => {
    const url = new URL(value);
    if (url.protocol !== 'https:' || url.username || url.password || url.search || url.hash || url.pathname !== '/') fail('INVALID_ORIGINS');
    return url.origin;
  }))].join(',');
}
export function prepareSecrets(args, { roots = [ROOT], acl = checkPrivateAcl } = {}) {
  const keyPath = externalFile(args['service-account'], roots);
  const cronPath = externalFile(args['cron-secret-file'], roots);
  acl(keyPath); acl(cronPath);
  const account = JSON.parse(fs.readFileSync(keyPath,'utf8').replace(/^\uFEFF/, ''));
  if (account.type !== 'service_account' || account.project_id !== PROJECT || account.client_email !== EMAIL ||
      !/^[a-f0-9]+$/i.test(account.private_key_id ?? '')) fail('CREDENTIAL_IDENTITY_MISMATCH');
  const key = createPrivateKey(account.private_key);
  if (key.asymmetricKeyType !== 'rsa' || key.asymmetricKeyDetails.modulusLength < 2048) fail('INVALID_PRIVATE_KEY');
  const cron = fs.readFileSync(cronPath,'utf8').replace(/\r?\n$/, '');
  if (!/^[A-Za-z0-9_-]{32,}$/.test(cron)) fail('INVALID_CRON_SECRET');
  return { FIREBASE_PROJECT_ID:PROJECT,
    FIREBASE_SERVICE_ACCOUNT_BASE64:Buffer.from(JSON.stringify(account)).toString('base64'),
    UNIFLOW_CRON_SECRET:cron, UNIFLOW_WEB_ORIGINS:validateOrigins(args['web-origins']) };
}
export function selectMissing(values, inventory) {
  if (!Array.isArray(inventory)) fail('INVALID_SECRET_INVENTORY');
  const missing = {};
  for (const [name,value] of Object.entries(values)) {
    const existing = inventory.find(item => item.name === name);
    if (!existing) missing[name] = value;
    else {
      // CLI 3.8.0/API puts the SHA-256 digest in `value`, not plaintext.
      // Also accept the explicit digest form used by inventory fixtures.
      const digest = existing.digest ?? existing.value;
      if (typeof digest !== 'string' || !/^[a-f0-9]{64}$/i.test(digest) ||
          digest.toLowerCase() !== createHash('sha256').update(value).digest('hex')) fail('EXISTING_SECRET_MISMATCH');
    }
  }
  return missing;
}
export function worktreeRoots(root) {
  const output = execFileSync('git', ['-C', root, 'worktree', 'list', '--porcelain', '-z'], {
    encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'],
  });
  const roots = output.split('\0').filter(field => field.startsWith('worktree ')).map(field => field.slice(9));
  if (!roots.length) fail('WORKTREE_INVENTORY_UNAVAILABLE');
  return roots.map(worktree => {
    try {
      return fs.realpathSync(worktree);
    } catch (error) {
      // A removed worktree can still be registered with Git.
      if (error.code === 'ENOENT' && !fs.existsSync(worktree)) return path.resolve(worktree);
      throw error;
    }
  });
}
function cli(args, cwd) {
  const npmEntry = path.join(path.dirname(process.execPath), 'node_modules','npm','bin','npx-cli.js');
  if (process.platform === 'win32' && !fs.existsSync(npmEntry)) fail('NPX_ENTRYPOINT_MISSING');
  const exe = process.platform === 'win32' ? process.execPath : 'npx';
  const argv = [...(process.platform === 'win32' ? [npmEntry] : []), '--yes','supabase@3.8.0',...args];
  const env = Object.fromEntries(Object.entries(process.env).filter(([name]) =>
    !name.toUpperCase().startsWith('SUPABASE_') || name.toUpperCase() === 'SUPABASE_ACCESS_TOKEN'));
  const result = spawnSync(exe, argv, { cwd, env, shell:false, encoding:'utf8', stdio:['ignore','pipe','pipe'], timeout:120000 });
  if (result.status !== 0 || result.error) fail('SUPABASE_CLI_FAILED');
  return result.stdout;
}
function withPrivateDirectory(action) {
  const dir = fs.realpathSync(fs.mkdtempSync(path.join(os.tmpdir(), 'uniflow-secrets-')));
  try {
    // Restrict the EMPTY directory before placing any secret inside it.
    if (process.platform === 'win32') execFileSync('icacls.exe', [dir,'/inheritance:r','/grant:r','*'+currentSid()+':(OI)(CI)F'], {stdio:'ignore'});
    else fs.chmodSync(dir,0o700);
    return action(dir);
  } finally {
    fs.rmSync(dir, { recursive: true, force: true });
  }
}
export function withPrivateEnv(values, action, dir) {
  if (dir === undefined) return withPrivateDirectory(privateDir => withPrivateEnv(values, action, privateDir));
  const file = path.join(dir, 'secrets.env');
  fs.writeFileSync(file,Object.entries(values).map(([name,value])=>name+'='+value).join('\n')+'\n',{flag:'wx',mode:0o600});
  try {
    checkPrivateAcl(file);
    return action(file);
  } finally {
    fs.unlinkSync(file);
  }
}
export function main(argv, { root = ROOT, runCli = cli, prepare = prepareSecrets } = {}) {
  const args = parseArgs(argv);
  const roots = worktreeRoots(root);
  const values = prepare(args, { roots });
  if (!args.apply) {
    console.log('DRY_RUN_VALID: local identity/key/ACL/origins checked; no files created or Cloud calls made.');
    return;
  }
  const head = execFileSync('git',['-C',root,'rev-parse','HEAD'],{encoding:'utf8',stdio:['ignore','pipe','pipe']}).trim();
  if (args['approved-sha'] !== head || !/^[a-f0-9]{40}$/.test(head)) fail('APPROVED_SHA_REQUIRED');
  const changes = execFileSync('git',['-C',root,'status','--porcelain'],{encoding:'utf8',stdio:['ignore','pipe','pipe']}).trim();
  if (changes) fail('CLEAN_REVIEWED_CHECKOUT_REQUIRED');
  withPrivateDirectory(dir => {
    if (roots.some(worktree => inside(worktree, dir))) fail('REPOSITORY_TEMP_FORBIDDEN');
    // Explicit workdir stops config discovery above the private directory.
    const flags = ['--workdir', dir, '--remote='+REF];
    const response = JSON.parse(runCli(['secrets', 'list', ...flags, '--output', 'json'], dir));
    const missing = selectMissing(values, Array.isArray(response) ? response : response?.secrets);
    if (Object.keys(missing).length) {
      withPrivateEnv(missing, file => runCli(['secrets', 'set', ...flags, '--env-file', file, '--yes'], dir), dir);
    }
  });
  console.log('SECRET_SETUP_COMPLETE: existing equal secrets preserved; CLI output suppressed.');
}
if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  try { main(process.argv.slice(2)); }
  catch { console.error('SECRET_SETUP_FAILED: details suppressed; verify local ACL/identity/target, inventory digests and approved SHA.'); process.exitCode=1; }
}
