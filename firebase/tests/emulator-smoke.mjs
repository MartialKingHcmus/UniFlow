import assert from 'node:assert/strict';

const project = 'demo-uniflow';
const authBase = 'http://127.0.0.1:9099';
const dbBase = `http://127.0.0.1:8080/v1/projects/${project}/databases/(default)/documents`;
const seed = process.argv.includes('--seed');
const password = '12345678'; // Auth Emulator accounts only; never use in cloud.

async function account(email) {
  const action = async (name) => fetch(
    `${authBase}/identitytoolkit.googleapis.com/v1/accounts:${name}?key=demo-local-only`,
    { method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password, returnSecureToken: true }) }
  );
  let response = await action('signUp');
  if (seed && response.status === 400) response = await action('signInWithPassword');
  const data = await response.json();
  assert.equal(response.status, 200, `Auth Emulator account ${email}: ${JSON.stringify(data)}`);
  return data;
}

async function document(path, token, method = 'GET', body) {
  return fetch(`${dbBase}/${path}`, {
    method,
    headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
    body: body ? JSON.stringify({ fields: body }) : undefined
  });
}

const string = (value) => ({ stringValue: value });
const integer = (value) => ({ integerValue: String(value) });
const timestamp = (value) => ({ timestampValue: value });
const sampleEvent = {
  type: string('CLASS'), title: string('Lớp thử nghiệm'),
  startAt: timestamp('2026-12-07T01:00:00Z'),
  endAt: timestamp('2026-12-07T02:30:00Z'), timezone: string('Asia/Ho_Chi_Minh')
};

if (seed) {
  for (const email of ['a@abc.cc', 'b@abc.cc', 'c@abc.cc']) {
    const user = await account(email);
    if (email === 'a@abc.cc') {
      assert.equal((await document(`users/${user.localId}/semesters/demo-semester`, user.idToken, 'PATCH', {
        label: string('Học kỳ demo'), startDate: string('2026-09-01'),
        endDate: string('2027-01-31'), createdAt: timestamp('2026-09-01T00:00:00Z')
      })).status, 200);
      assert.equal((await document(`users/${user.localId}/courses/demo-course-1`, user.idToken, 'PATCH', {
        semesterId: string('demo-semester'), courseCode: string('CSC1000'),
        courseName: string('Môn demo'), credits: integer(3), status: string('STUDYING'),
        createdAt: timestamp('2026-09-01T00:00:00Z'), updatedAt: timestamp('2026-09-01T00:00:00Z')
      })).status, 200);
    }
    console.log(`Seeded ${email} with UID ${user.localId}`);
  }
  console.log('Emulator seed completed; password is documented in this local-only script.');
} else {
  const suffix = Date.now().toString(36);
  const owner = await account(`owner-${suffix}@example.test`);
  const other = await account(`other-${suffix}@example.test`);
  const path = `users/${owner.localId}/events/test-class`;
  assert.equal((await document(path, owner.idToken, 'PATCH', sampleEvent)).status, 200, 'owner create');
  assert.equal((await document(path, owner.idToken)).status, 200, 'owner read');
  assert.equal((await document(path, other.idToken)).status, 403, 'cross-user read denied');
  assert.equal((await document(path, other.idToken, 'PATCH', sampleEvent)).status, 403, 'cross-user write denied');
  assert.equal((await document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, endAt: timestamp('2026-12-07T00:30:00Z')
  })).status, 403, 'invalid interval denied');
  assert.equal((await document(`users/${owner.localId}/notifications/n1`, owner.idToken, 'PATCH', {
    type: string('TEST')
  })).status, 403, 'client notification write denied');
  assert.equal((await document(`users/${owner.localId}/unreviewed/x`, owner.idToken, 'PATCH', {
    value: string('blocked')
  })).status, 403, 'unknown collection denied');
  assert.equal((await document(`users/${owner.localId}/semesters/s1`, owner.idToken, 'PATCH', {
    label: string('Test')
  })).status, 200, 'owner semester write');
  assert.equal((await document(`users/${owner.localId}/semesters/s1`, other.idToken)).status, 403,
    'cross-user semester read denied');
  assert.equal((await document(path, owner.idToken, 'DELETE')).status, 200, 'owner delete');
  console.log('Firestore Rules: 10 checks passed on demo-uniflow Emulator.');
}
