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
const boolean = (value) => ({ booleanValue: value });
const timestamp = (value) => ({ timestampValue: value });
const baseLegacyEvent = {
  type: string('CLASS'), title: string('Lịch cũ'),
  startAt: timestamp('2026-12-07T01:00:00Z'),
  endAt: timestamp('2026-12-07T02:30:00Z'), timezone: string('Asia/Ho_Chi_Minh')
};
const sampleEvent = {
  ...baseLegacyEvent,
  title: string('Lớp thử nghiệm'),
  temporalKind: string('INTERVAL'),
  sourceType: string('TIMETABLE'),
  sourceId: string('test-class'),
  semesterId: string('demo-semester'),
  courseId: string('demo-course-1'),
  weekday: integer(1),
  startMinute: integer(480),
  endMinute: integer(570),
  room: string('A101'),
  effectiveFrom: string('2026-12-07'),
  effectiveUntil: string('2027-01-25'),
  repeatsWeekly: boolean(true)
};
const sampleExamEvent = {
  type: string('EXAM'), title: string('Thi cuối kỳ'),
  startAt: timestamp('2026-12-20T01:00:00Z'),
  endAt: timestamp('2026-12-20T03:00:00Z'), timezone: string('Asia/Ho_Chi_Minh')
};
const sampleDueAtDeadline = {
  title: string('Nộp báo cáo'),
  timezone: string('Asia/Ho_Chi_Minh'),
  dueAt: timestamp('2026-12-22T10:00:00Z'),
  priority: string('HIGH'),
  completed: boolean(false),
  requestId: string('req-dl-1'),
  createdAt: timestamp('2026-12-17T00:00:00Z'),
  updatedAt: timestamp('2026-12-17T00:00:00Z')
};
const sampleDueDateDeadline = {
  title: string('Ôn tập chương 3'),
  timezone: string('Asia/Ho_Chi_Minh'),
  dueDate: string('2026-12-24'),
  priority: string('MEDIUM'),
  completed: boolean(true),
  courseId: string('demo-course-1'),
  semesterId: string('demo-semester'),
  requestId: string('req-dl-2'),
  createdAt: timestamp('2026-12-17T00:00:00Z'),
  updatedAt: timestamp('2026-12-17T00:00:00Z')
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
  assert.equal((await document(path, owner.idToken, 'PATCH', sampleEvent)).status, 200, 'owner create valid CLASS');
  assert.equal((await document(path, owner.idToken)).status, 200, 'owner read');
  assert.equal((await document(path, other.idToken)).status, 403, 'cross-user read denied');
  assert.equal((await document(path, other.idToken, 'PATCH', sampleEvent)).status, 403, 'cross-user write denied');
  assert.equal((await document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, endAt: timestamp('2026-12-07T00:30:00Z')
  })).status, 403, 'invalid interval denied');
  assert.equal((await document(`users/${owner.localId}/events/incomplete-class`, owner.idToken, 'PATCH',
    baseLegacyEvent)).status, 403, 'incomplete CLASS denied for client writes');
  assert.equal((await document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, sourceId: string('wrong-id')
  })).status, 403, 'mismatched sourceId denied');
  assert.equal((await document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, weekday: integer(8)
  })).status, 403, 'invalid weekday denied');
  assert.equal((await document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, startMinute: integer(600), endMinute: integer(570)
  })).status, 403, 'inverted minutes denied');
  assert.equal((await document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, repeatsWeekly: boolean(false)
  })).status, 403, 'one-time CLASS with mismatched dates denied');

  const examPath = `users/${owner.localId}/events/test-exam`;
  assert.equal((await document(examPath, owner.idToken, 'PATCH', sampleExamEvent)).status, 200, 'owner create EXAM');
  assert.equal((await document(examPath, owner.idToken, 'DELETE')).status, 200, 'owner delete EXAM');

  const legacyPath = `users/${owner.localId}/events/legacy-seeded`;
  assert.equal((await document(legacyPath, 'owner', 'PATCH', baseLegacyEvent)).status, 200, 'admin seed legacy');
  assert.equal((await document(legacyPath, owner.idToken)).status, 200, 'owner reads legacy');
  assert.equal((await document(legacyPath, other.idToken)).status, 403, 'cross-user legacy read denied');
  assert.equal((await document(legacyPath, owner.idToken, 'DELETE')).status, 200, 'owner deletes legacy');

  const dl1 = `users/${owner.localId}/deadlines/dl-1`;
  const dl2 = `users/${owner.localId}/deadlines/dl-2`;
  assert.equal((await document(dl1, owner.idToken, 'PATCH', sampleDueAtDeadline)).status, 200, 'owner create dueAt deadline');
  assert.equal((await document(dl2, owner.idToken, 'PATCH', sampleDueDateDeadline)).status, 200, 'owner create dueDate deadline');
  assert.equal((await document(dl1, other.idToken)).status, 403, 'cross-user deadline read denied');
  assert.equal((await document(dl1, other.idToken, 'PATCH', sampleDueAtDeadline)).status, 403, 'cross-user deadline write denied');
  assert.equal((await document(`users/${owner.localId}/deadlines/dl-both`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, dueDate: string('2026-12-22')
  })).status, 403, 'deadline with both dueAt and dueDate denied');
  const { dueAt: _omittedDueAt, ...noDueDeadline } = sampleDueAtDeadline;
  assert.equal((await document(`users/${owner.localId}/deadlines/dl-none`, owner.idToken, 'PATCH',
    noDueDeadline)).status, 403, 'deadline without dueAt or dueDate denied');
  assert.equal((await document(`users/${owner.localId}/deadlines/dl-prio`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, priority: string('URGENT')
  })).status, 403, 'invalid deadline priority denied');
  assert.equal((await document(`users/${owner.localId}/deadlines/dl-req`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, requestId: string('')
  })).status, 403, 'empty deadline requestId denied');
  assert.equal((await document(dl1, owner.idToken, 'DELETE')).status, 200, 'owner delete dl1');
  assert.equal((await document(dl2, owner.idToken, 'DELETE')).status, 200, 'owner delete dl2');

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
  console.log('Firestore Rules: 29 checks passed on demo-uniflow Emulator.');
}
