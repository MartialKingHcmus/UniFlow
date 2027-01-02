// Explicit, opt-in acceptance against hosted Firebase and Supabase. No Gemini calls.
import { readFile } from 'node:fs/promises';
import { createRequire } from 'node:module';
import { createHash, randomUUID } from 'node:crypto';

const args = process.argv.slice(2);
if (args.length !== 5 || args[0] !== '--run-hosted' || args[1] !== '--service-account' || args[3] !== '--project-url') {
  console.error('Usage: node supabase/tests/hosted-project-api.mjs --run-hosted --service-account /private/service-account.json --project-url https://REF.supabase.co');
  process.exit(1);
}
if (!/^https:\/\/[a-z0-9-]+\.supabase\.co$/.test(args[4]) ||
    process.env.FIRESTORE_EMULATOR_HOST || process.env.FIREBASE_AUTH_EMULATOR_HOST) {
  console.error('Hosted verification requires an explicit Supabase URL and no Firebase emulator variables');
  process.exit(1);
}
const require = createRequire(new URL('../../functions/package.json', import.meta.url));
const { cert, initializeApp, deleteApp } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { initializeFirestore } = require('firebase-admin/firestore');
const runId = randomUUID(), pid = `tv3-hosted-${runId}`, users = [];
let app, db, auth, checks = 0, step = 'configuration', failed = false;
const base = `${args[4]}/functions/v1/project-api/`;
class CheckError extends Error {}
function check(condition, label) {
  step = label;
  if (!condition) throw new CheckError(label);
  checks++;
  console.log(`PASS ${label}`);
}
async function response(user, name, data, method = 'POST', headers = {}) {
  step = name.split('?')[0];
  return await fetch(base + name, {
    method, redirect: 'error', signal: AbortSignal.timeout(60000),
    headers: { ...(user ? { Authorization: `Bearer ${user.token}` } : {}), ...headers },
    ...(method === 'POST' ? { body: data } : {}),
  });
}
async function invoke(user, name, data, expected, label = name) {
  const payload = JSON.stringify({ data });
  let res;
  try { res = await response(user, name, payload, 'POST', { 'Content-Type': 'application/json' }); }
  catch (error) {
    // Only replay idempotent commands with the same requestId, never AI or file bytes.
    if (!data.requestId || !['projectCommand', 'projectP1Command'].includes(name) ||
        !['TimeoutError', 'TypeError'].includes(error.name)) throw error;
    console.log(`RETRY ${label}: transport interrupted; retaining requestId`);
    res = await response(user, name, payload, 'POST', { 'Content-Type': 'application/json' });
  }
  const body = await res.json();
  check(expected ? body.error?.status === expected : res.ok && body.error === undefined, label);
  return body.result;
}
const command = (user, action, payload, expected) => invoke(user, 'projectCommand', {
  projectId: pid, action, payload, requestId: randomUUID(),
}, expected, action + (expected ? ` rejects ${expected}` : ''));
const p1 = (user, action, payload) => invoke(user, 'projectP1Command', {
  projectId: pid, action, payload, requestId: randomUUID(),
}, undefined, action);
const did = randomUUID(), leaderDid = randomUUID();
// The reported PDF size/name exercise real Storage bytes, not only metadata.
const bytes = Buffer.alloc(5 * 1024 * 1024, 32);
Buffer.from('%PDF-1.4\n% UniFlow synthetic transfer fixture\n').copy(bytes);
Buffer.from('\n%%EOF\n').copy(bytes, bytes.length - 7);
const callableLong = value => ({ '@type': 'type.googleapis.com/google.protobuf.Int64Value', value: String(value) });
const file = { fileName: '2026.findings-acl.1147.pdf', mimeType: 'application/pdf', sizeBytes: bytes.length,
  sha256: createHash('sha256').update(bytes).digest('hex') };
const fileCommand = (user, action, expected, documentId = did, details = file) => invoke(user, 'projectFileCommand', {
  projectId: pid, documentId, action, file: { ...details, sizeBytes: callableLong(details.sizeBytes) },
}, expected, `file ${action}` + (expected ? ` rejects ${expected}` : ''));
const fileRoute = (name, documentId = did) => `${name}?projectId=${encodeURIComponent(pid)}&documentId=${encodeURIComponent(documentId)}`;
async function upload(user, documentId = did, data = bytes) {
  const res = await response(user, fileRoute('projectFileUpload', documentId), data, 'POST', { 'Content-Type': file.mimeType });
  return { res, body: await res.json() };
}
try {
  const account = JSON.parse(await readFile(args[2], 'utf8'));
  const android = JSON.parse(await readFile(new URL('../../android/app/google-services.json', import.meta.url), 'utf8'));
  if (account.type !== 'service_account' || account.project_id !== android.project_info.project_id) throw new CheckError('service-account project mismatch');
  const client = android.client.find(c => c.client_info?.android_client_info?.package_name === 'vn.hcmus.uniflow');
  const apiKey = client?.api_key?.[0]?.current_key;
  if (!apiKey) throw new CheckError('Android Firebase API configuration missing');
  const credential = cert(account);
  app = initializeApp({ credential, projectId: account.project_id });
  auth = getAuth(app); db = initializeFirestore(app, { preferRest: true });
  step = 'Firestore connectivity';
  const access = await credential.getAccessToken();
  const databaseResponse = await fetch(`https://firestore.googleapis.com/v1/projects/${account.project_id}/databases/(default)`, {
    headers: { Authorization: `Bearer ${access.access_token}` }, redirect: 'error', signal: AbortSignal.timeout(30000),
  });
  const database = await databaseResponse.json();
  if (database.error?.details?.some(detail => detail.reason === 'SERVICE_DISABLED')) {
    throw new CheckError('Firestore API SERVICE_DISABLED; configure the approved Firebase test project first');
  }
  check(databaseResponse.ok && database.type === 'FIRESTORE_NATIVE', 'Firebase default database is available in Native mode');
  check(!(await db.doc(`projects/${pid}`).get()).exists, 'isolated fixture project does not exist');
  for (const role of ['owner', 'leader', 'member', 'outsider']) {
    step = `create synthetic ${role}`;
    const uid = `tv3-hosted-${runId}-${role}`;
    await auth.createUser({ uid, email: `${uid}@example.test` });
    const user = { uid }; users.push(user);
    const token = await auth.createCustomToken(uid);
    const res = await fetch(`https://identitytoolkit.googleapis.com/v1/accounts:signInWithCustomToken?key=${encodeURIComponent(apiKey)}`, {
      method: 'POST', redirect: 'error', signal: AbortSignal.timeout(30000),
      headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ token, returnSecureToken: true }),
    });
    const signedIn = await res.json();
    if (!res.ok || !signedIn.idToken) throw new CheckError('synthetic Firebase sign-in failed');
    user.token = signedIn.idToken;
  }
  const [owner, leader, member, outsider] = users;
  const clientDocument = (user, path, method = 'GET') => fetch(
    `https://firestore.googleapis.com/v1/projects/${account.project_id}/databases/(default)/documents/${path}` +
      (method === 'PATCH' ? '?updateMask.fieldPaths=title' : ''), {
      method, redirect: 'error', signal: AbortSignal.timeout(30000),
      headers: { Authorization: `Bearer ${user.token}`, 'Content-Type': 'application/json' },
      ...(method === 'PATCH' ? { body: JSON.stringify({ fields: { title: { stringValue: 'Blocked fixture edit' } } }) } : {}),
    });
  const deadlineAt = Date.now() + 86400000;
  await command(owner, 'createProject', { title: '[TV3 smoke] Hosted acceptance', description: '', courseId: null,
    deadlineAt: callableLong(deadlineAt), version: 0 });
  const createdProject = await db.doc(`projects/${pid}`).get();
  check(createdProject.get('courseId') === null && createdProject.get('deadlineAt').toMillis() === deadlineAt,
    'Android callable payload creates a standalone project with a Long deadline');
  const invite = await command(owner, 'createInvite', { hours: 1 });
  for (const user of [leader, member]) {
    await command(user, 'requestJoin', { code: invite.code });
    await command(owner, 'respondInvite', { uid: user.uid, accept: true });
  }
  await command(owner, 'changeRole', { uid: leader.uid, role: 'LEADER' });
  for (const [user, expected, label] of [[owner, 200, 'Owner client reads project'],
    [member, 200, 'Member client reads project'], [outsider, 403, 'Outsider client read denied']]) {
    const res = await clientDocument(user, `projects/${pid}`);
    await res.body?.cancel(); check(res.status === expected, label);
  }
  const directWrite = await clientDocument(owner, `projects/${pid}`, 'PATCH');
  await directWrite.body?.cancel(); check(directWrite.status === 403, 'client project writes stay denied by deployed Rules');
  await fileCommand(member, 'prepare', 'PERMISSION_DENIED');
  await fileCommand(outsider, 'prepare', 'PERMISSION_DENIED');
  await fileCommand(owner, 'prepare', 'INVALID_ARGUMENT', did, { ...file, fileName: '../hosted-test.txt' });
  await fileCommand(owner, 'prepare');
  await fileCommand(owner, 'finalize', 'NOT_FOUND');
  const denied = await upload(member, did, bytes.subarray(0, 64));
  check(denied.res.status === 403 && denied.body.error?.status === 'PERMISSION_DENIED', 'member upload denied');
  const saved = await upload(owner);
  check(saved.res.ok && saved.body.result?.status === 'READY', 'owner upload to real Supabase Storage');
  const doc = db.doc(`projects/${pid}/documents/${did}`);
  check((await doc.get()).get('storageProvider') === 'supabase', 'Firestore records Supabase provider');
  const alreadySaved = await fileCommand(owner, 'prepare');
  check(alreadySaved.status === 'READY', 'retry discovers READY and skips uploading bytes');
  await fileCommand(owner, 'finalize');
  const redundantUpload = await upload(owner, did, bytes.subarray(0, 64));
  check(redundantUpload.res.status === 400 && redundantUpload.body.error?.status === 'INVALID_ARGUMENT', 'READY file rejects another byte upload');
  // Simulate an object stored before the metadata finalization reached Firestore.
  await doc.update({ status: 'PENDING', uploadLease: null, uploadLeaseUntil: null });
  const retry = await upload(owner);
  check(retry.res.ok && retry.body.result?.status === 'READY', 'pending retry recovers the same immutable Storage object');
  const download = await response(member, fileRoute('projectFileDownload'), undefined, 'GET');
  const downloaded = Buffer.from(await download.arrayBuffer());
  check(download.status === 200 && downloaded.equals(bytes), 'member downloads identical private bytes');
  check(download.headers.get('cache-control') === 'private, no-store', 'download disables shared caching');
  check(createHash('sha256').update(downloaded).digest('hex') === file.sha256, 'download checksum matches');
  const metadata = (await doc.get()).data();
  check(!['url', 'downloadUrl', 'downloadToken', 'firebaseStorageDownloadTokens'].some(k => k in metadata), 'metadata contains no public download capability');
  const publicAttempt = await fetch(`${args[4]}/storage/v1/object/public/project-files/${metadata.storagePath}`, { redirect: 'error', signal: AbortSignal.timeout(30000) });
  await publicAttempt.body?.cancel();
  check(!publicAttempt.ok, 'real stored object cannot be fetched publicly');
  const anonymous = await response(null, fileRoute('projectFileDownload'), undefined, 'GET');
  await anonymous.body?.cancel(); check(anonymous.status === 401, 'anonymous download denied');
  const external = await response(outsider, fileRoute('projectFileDownload'), undefined, 'GET');
  await external.body?.cancel(); check(external.status === 403, 'outsider download denied');
  const resource = await p1(owner, 'saveResource', { title: 'Hosted test file', documentId: did, version: 0 });
  await fileCommand(owner, 'delete', 'FAILED_PRECONDITION');
  await p1(owner, 'deleteResource', { id: resource.id, version: 1 });
  await fileCommand(member, 'delete', 'PERMISSION_DENIED');
  await fileCommand(leader, 'prepare', undefined, leaderDid);
  const leaderUpload = await upload(leader, leaderDid);
  check(leaderUpload.res.ok && leaderUpload.body.result?.status === 'READY', 'leader upload to real Storage');
  await fileCommand(leader, 'delete', undefined, leaderDid);
  await command(owner, 'removeMember', { uid: member.uid });
  const removed = await response(member, fileRoute('projectFileDownload'), undefined, 'GET');
  await removed.body?.cancel(); check(removed.status === 403, 'removed member loses download access with existing token');
  const removedRead = await clientDocument(member, `projects/${pid}/documents/${did}`);
  await removedRead.body?.cancel(); check(removedRead.status === 403, 'removed member loses direct metadata access');
  await auth.revokeRefreshTokens(outsider.uid);
  await invoke(outsider, 'projectCommand', {}, 'UNAUTHENTICATED', 'revoked Firebase session denied');
  await fileCommand(owner, 'delete');
  await fileCommand(owner, 'delete');
  await fileCommand(owner, 'prepare');
  await command(owner, 'deleteProject', { version: 1 });
  const deletedUpload = await upload(owner, did, bytes.subarray(0, 64));
  check(deletedUpload.res.status === 404, 'deleted project rejects upload');
  console.log(`${checks} hosted checks passed; no live AI request.`);
} catch (error) {
  failed = true;
  console.error(`Hosted verification failed at ${error instanceof CheckError ? error.message : step}; provider details hidden.`);
  const code = error?.code;
  console.error(`Error type: ${error?.name ?? 'unknown'}; code: ${typeof code === 'number' || (typeof code === 'string' && /^[a-z/_-]{1,80}$/i.test(code)) ? code : 'hidden'}`);
  const cause = error?.cause?.code;
  if (typeof cause === 'string' && /^[A-Z0-9_]{1,60}$/.test(cause)) console.error(`Transport cause: ${cause}`);
} finally {
  let cleanupFailed = false;
  // Only touch this random fixture project and the users created by this process.
  if (db && users[0]?.token) {
    try {
      const project = db.doc(`projects/${pid}`), snap = await project.get();
      if (snap.exists) {
        if (snap.get('ownerUid') !== users[0].uid) throw new CheckError('fixture ownership changed');
        await project.update({ deleted: false });
        await db.recursiveDelete(project.collection('resources'));
        for (const doc of (await project.collection('documents').get()).docs) {
          await doc.ref.update({ uploadLease: null, uploadLeaseUntil: null });
          await fileCommand(users[0], 'delete', undefined, doc.id);
        }
        const invites = await db.collection('projectInviteCodes').where('projectId', '==', pid).get();
        for (const invite of invites.docs) await invite.ref.delete();
        await db.recursiveDelete(project);
      }
    } catch { cleanupFailed = true; console.error(`Project fixture cleanup incomplete: ${pid}; details hidden.`); }
  }
  for (const user of users) {
    try {
      const receipts = await db.collection('projectOperations').where('uid', '==', user.uid).get();
      for (const receipt of receipts.docs) await receipt.ref.delete();
      await db.recursiveDelete(db.doc(`users/${user.uid}`));
      await auth.deleteUser(user.uid);
    } catch { cleanupFailed = true; console.error('Synthetic user cleanup incomplete; details hidden.'); }
  }
  if (!cleanupFailed) console.log('Hosted fixture cleanup: PASS');
  failed ||= cleanupFailed;
  if (db) await db.terminate();
  if (app) await deleteApp(app);
  process.exitCode = failed ? 1 : 0;
}
