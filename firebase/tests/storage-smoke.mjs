import assert from 'node:assert/strict';

const project = 'demo-uniflow';
const storageBase = `http://127.0.0.1:9199/v0/b/${project}.appspot.com/o`;
const suffix = Date.now().toString(36);

async function account(prefix) {
  const response = await fetch(
    'http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo-local-only',
    { method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: `${prefix}-${suffix}@example.test`, password: '12345678', returnSecureToken: true }) }
  );
  const value = await response.json();
  assert.equal(response.status, 200, `Auth Emulator signup failed: ${JSON.stringify(value)}`);
  return value;
}

function objectUrl(path) { return `${storageBase}/${encodeURIComponent(path)}`; }
function uploadUrl(path) { return `${storageBase}?name=${encodeURIComponent(path)}`; }
function headers(token) { return token ? { Authorization: `Bearer ${token}` } : {}; }
async function upload(path, token) {
  return fetch(uploadUrl(path), {
    method: 'POST', headers: { ...headers(token), 'Content-Type': 'application/pdf',
      'X-Goog-Upload-Protocol': 'raw' }, body: Buffer.from('%PDF-1.4 demo')
  });
}

const owner = await account('storage-owner');
const other = await account('storage-other');
const ownPath = `users/${owner.localId}/documents/test-doc/test.pdf`;
const unknownPath = `users/${owner.localId}/unreviewed/test.pdf`;
const projectId = `storage-${suffix}`;
const projectPath = `projects/${projectId}/test.pdf`;
const canonicalPath = `projects/${projectId}/documents/test-doc/test.pdf`;
const temporaryPath = `projectUploads/${projectId}/test-doc/test.pdf`;
const root = `projects/${projectId}`;
const firestoreBase = `http://127.0.0.1:8080/v1/projects/${project}/databases/(default)/documents`;
async function writeFixture(path, fields) {
  const result = await fetch(`${firestoreBase}/${path}`, {
    method: 'PATCH', headers: { ...headers('owner'), 'Content-Type': 'application/json' },
    body: JSON.stringify({ fields })
  });
  assert.equal(result.status, 200, `Firestore fixture: ${path}`);
}
async function read(path, token) {
  return (await fetch(`${objectUrl(path)}?alt=media`, { headers: headers(token) })).status;
}

assert.equal((await upload(ownPath, owner.idToken)).status, 200, 'owner upload');
assert.equal((await fetch(`${objectUrl(ownPath)}?alt=media`, { headers: headers(owner.idToken) })).status,
  200, 'owner read');
assert.equal((await fetch(`${objectUrl(ownPath)}?alt=media`, { headers: headers(other.idToken) })).status,
  403, 'cross-user read denied');
assert.equal((await upload(ownPath, other.idToken)).status, 403, 'cross-user overwrite denied');
assert.equal((await fetch(`${objectUrl(ownPath)}?alt=media`)).status, 403, 'unauthenticated read denied');
assert.equal((await upload(unknownPath, owner.idToken)).status, 403, 'unknown path denied');
assert.equal((await upload(projectPath, owner.idToken)).status, 403, 'project client upload denied');
const deletion = await fetch(objectUrl(ownPath), { method: 'DELETE', headers: headers(owner.idToken) });
assert.ok([200, 204].includes(deletion.status), `owner delete status ${deletion.status}`);
await writeFixture(root, {});
await writeFixture(`${root}/members/${owner.localId}`, { role: { stringValue: 'OWNER' } });
for (const path of [projectPath, canonicalPath, temporaryPath]) {
  assert.equal((await upload(path, 'owner')).status, 200, 'admin fixture upload');
}
assert.equal(await read(projectPath, owner.idToken), 200, 'active legacy project member read');
assert.equal(await read(projectPath, other.idToken), 403, 'project outsider denied');
assert.equal(await read(projectPath), 403, 'anonymous project read denied');
assert.equal(await read(canonicalPath, owner.idToken), 403, 'canonical file requires server access');
assert.equal(await read(temporaryPath, owner.idToken), 403, 'temporary file is private');
await writeFixture(root, { deleted: { booleanValue: true } });
assert.equal(await read(projectPath, owner.idToken), 403, 'deleted project denied with stale membership');
await writeFixture(root, { deleted: { booleanValue: false } });
assert.equal((await fetch(`${firestoreBase}/${root}/members/${owner.localId}`, {
  method: 'DELETE', headers: headers('owner')
})).status, 200, 'remove membership fixture');
assert.equal(await read(projectPath, owner.idToken), 403, 'revoked project member denied');
console.log('Storage Rules checks passed on demo-uniflow Emulator.');
