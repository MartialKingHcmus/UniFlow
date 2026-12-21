// Prepare/clean an isolated account for the opt-in Android SDK test. Never print tokens.
import { readFile, writeFile, mkdir, mkdtemp, chmod, stat, rename, rm } from 'node:fs/promises';
import { dirname, join, resolve } from 'node:path';
import { createRequire } from 'node:module';
import { randomUUID } from 'node:crypto';

const [mode, ...args] = process.argv.slice(2);
const options = new Map();
for (let i = 0; i < args.length; i += 2) options.set(args[i], args[i + 1]);
if (!['--prepare', '--cleanup'].includes(mode) || args.length % 2 ||
    !options.get('--service-account') || !options.get('--fixture') ||
    (mode === '--prepare' && !/^https:\/\/[a-z0-9-]+\.supabase\.co$/.test(options.get('--project-url') ?? ''))) {
  console.error('Use --prepare|--cleanup --service-account /private/account.json --fixture /private/sdk.json [--project-url https://REF.supabase.co]');
  process.exit(1);
}
if (process.env.FIRESTORE_EMULATOR_HOST || process.env.FIREBASE_AUTH_EMULATOR_HOST) throw new Error('Hosted fixture cannot use emulators');
const require = createRequire(new URL('../../functions/package.json', import.meta.url));
const { cert, initializeApp, deleteApp } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { initializeFirestore } = require('firebase-admin/firestore');
let app, db, auth, staging, unrecordedUid;
const target = resolve(options.get('--fixture'));
let step = 'configuration';
try {
  const account = JSON.parse(await readFile(options.get('--service-account'), 'utf8'));
  const android = JSON.parse(await readFile(new URL('../../android/app/google-services.json', import.meta.url), 'utf8'));
  if (account.type !== 'service_account' || account.project_id !== android.project_info.project_id) throw new Error('Project mismatch');
  app = initializeApp({ credential: cert(account), projectId: account.project_id });
  auth = getAuth(app); db = initializeFirestore(app, { preferRest: true });
  if (mode === '--prepare') {
    step = 'private fixture storage';
    await mkdir(dirname(target), { recursive: true, mode: 0o700 });
    staging = await mkdtemp(join(dirname(target), '.env.sdk-'));
    await chmod(staging, 0o700);
    if (((await stat(staging)).mode & 0o777) !== 0o700) throw new Error('Private permissions required');
    let exists = false;
    try { await stat(target); exists = true; } catch (error) { if (error.code !== 'ENOENT') throw error; }
    if (exists) throw new Error('Clean the existing fixture before creating another');
    step = 'synthetic account';
    const uid = `tv3-sdk-${randomUUID()}`;
    await auth.createUser({ uid, email: `${uid}@example.test` }); unrecordedUid = uid;
    const fixture = { uid, firebaseProject: account.project_id, projectUrl: options.get('--project-url'),
      customToken: await auth.createCustomToken(uid), projectIds: [randomUUID(), randomUUID()],
      requestIds: [randomUUID(), randomUUID()], deadlineAt: Date.now() + 86400000 };
    const temporary = join(staging, 'sdk.json');
    await writeFile(temporary, JSON.stringify(fixture), { mode: 0o600 });
    await chmod(temporary, 0o600);
    if (((await stat(temporary)).mode & 0o777) !== 0o600) throw new Error('Private permissions required');
    await rename(temporary, target); unrecordedUid = null;
    console.log('Prepared private Android SDK fixture: one synthetic account, two isolated project IDs. Tokens hidden.');
  } else {
    step = 'fixture validation';
    const fixture = JSON.parse(await readFile(target, 'utf8'));
    if (!/^tv3-sdk-[a-f0-9-]{36}$/.test(fixture.uid) || fixture.firebaseProject !== account.project_id ||
        !/^https:\/\/[a-z0-9-]+\.supabase\.co$/.test(fixture.projectUrl) || !Array.isArray(fixture.projectIds) || fixture.projectIds.length !== 2 ||
        fixture.projectIds.some(id => !/^[a-f0-9-]{36}$/.test(id))) throw new Error('Invalid fixture scope');
    const client = android.client.find(c => c.client_info?.android_client_info?.package_name === 'vn.hcmus.uniflow');
    const signedIn = await fetch(`https://identitytoolkit.googleapis.com/v1/accounts:signInWithCustomToken?key=${encodeURIComponent(client.api_key[0].current_key)}`, {
      method: 'POST', redirect: 'error', signal: AbortSignal.timeout(30000), headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ token: await auth.createCustomToken(fixture.uid), returnSecureToken: true }),
    });
    const identity = await signedIn.json();
    if (!signedIn.ok || !identity.idToken) throw new Error('Fixture authentication failed');
    for (const pid of fixture.projectIds) {
      step = 'fixture project cleanup';
      const project = db.doc(`projects/${pid}`), snapshot = await project.get();
      if (!snapshot.exists) continue;
      if (snapshot.get('ownerUid') !== fixture.uid) throw new Error('Fixture ownership changed');
      const files = await project.collection('documents').get();
      if (files.docs.some(doc => (doc.get('uploadLeaseUntil')?.toMillis() ?? 0) > Date.now())) throw new Error('Fixture upload still has an active lease; retry cleanup later');
      if (snapshot.get('deleted')) await project.update({ deleted: false });
      for (const file of files.docs) {
        const res = await fetch(`${fixture.projectUrl}/functions/v1/project-api/projectFileCommand`, {
          method: 'POST', redirect: 'error', signal: AbortSignal.timeout(60000), headers: {
            Authorization: `Bearer ${identity.idToken}`, 'Content-Type': 'application/json',
          }, body: JSON.stringify({ data: { projectId: pid, documentId: file.id, action: 'delete' } }),
        });
        const result = await res.json();
        if (!res.ok || result.error) throw new Error('Fixture file cleanup failed');
      }
      await db.recursiveDelete(project);
    }
    step = 'fixture identity cleanup';
    for (const receipt of (await db.collection('projectOperations').where('uid', '==', fixture.uid).get()).docs) await receipt.ref.delete();
    await db.recursiveDelete(db.doc(`users/${fixture.uid}`));
    await auth.deleteUser(fixture.uid);
    await rm(target);
    console.log('Android SDK fixture cleanup: PASS (private files, projects, operation receipts and synthetic account).');
  }
} catch {
  if (unrecordedUid) await auth.deleteUser(unrecordedUid).catch(() => {});
  console.error(`SDK fixture operation failed at ${step}; private details hidden. Preserve the fixture file for cleanup.`);
  process.exitCode = 1;
} finally {
  if (staging) await rm(staging, { recursive: true, force: true });
  if (db) await db.terminate();
  if (app) await deleteApp(app);
}
