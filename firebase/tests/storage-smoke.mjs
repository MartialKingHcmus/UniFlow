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
      'X-Goog-Upload-Protocol': 'raw'
    }, body: Buffer.from('%PDF-1.4 demo')
  });
}
async function uploadAvatar(path, token, contentType, body = Buffer.from('demo image')) {
  const boundary = 'uniflow-avatar-emulator-test';
  const metadata = JSON.stringify({ name: path, contentType });
  const multipartBody = Buffer.concat([
    Buffer.from(`--${boundary}\r\nContent-Type: application/json; charset=utf-8\r\n\r\n${metadata}\r\n--${boundary}\r\nContent-Type: ${contentType}\r\n\r\n`),
    body,
    Buffer.from(`\r\n--${boundary}--`)
  ]);
  return fetch(uploadUrl(path), {
    method: 'POST',
    headers: { ...headers(token), 'Content-Type': `multipart/related; boundary=${boundary}`,
      'X-Goog-Upload-Protocol': 'multipart' },
    body: multipartBody
  });
}

const owner = await account('storage-owner');
const other = await account('storage-other');
const ownPath = `users/${owner.localId}/documents/test-doc/test.pdf`;
const unknownPath = `users/${owner.localId}/unreviewed/test.pdf`;
const projectPath = 'projects/test-project/test.pdf';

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

const avatarPath = `users/${owner.localId}/profile/avatar`;
const avatarUpload = await uploadAvatar(avatarPath, owner.idToken, 'image/png');
assert.equal(avatarUpload.status, 200, `owner avatar upload: ${await avatarUpload.text()}`);
const avatarMetadata = await fetch(objectUrl(avatarPath), { headers: headers(owner.idToken) });
assert.equal((await avatarMetadata.json()).contentType, 'image/png', 'avatar MIME metadata');
assert.equal((await fetch(`${objectUrl(avatarPath)}?alt=media`, { headers: headers(owner.idToken) })).status,
  200, 'owner avatar read');
assert.equal((await fetch(`${objectUrl(avatarPath)}?alt=media`, { headers: headers(other.idToken) })).status,
  403, 'cross-user avatar read denied');
assert.equal((await uploadAvatar(avatarPath, other.idToken, 'image/png')).status, 403,
  'cross-user avatar overwrite denied');
assert.equal((await uploadAvatar(avatarPath, owner.idToken, 'application/pdf')).status, 403,
  'non-image avatar denied');
assert.equal((await uploadAvatar(avatarPath, owner.idToken, 'image/png',
  Buffer.alloc(5 * 1024 * 1024))).status, 403, 'oversized avatar denied');
const avatarDeletion = await fetch(objectUrl(avatarPath), {
  method: 'DELETE', headers: headers(owner.idToken)
});
assert.ok([200, 204].includes(avatarDeletion.status), `owner avatar delete status ${avatarDeletion.status}`);
console.log('Storage Rules: 15 checks passed on demo-uniflow Emulator.');
