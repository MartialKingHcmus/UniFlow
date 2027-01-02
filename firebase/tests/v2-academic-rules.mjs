import assert from 'node:assert/strict';

// Deliberately hard-coded demo endpoints: never run this against Cloud.
const base = 'http://127.0.0.1:8080/v1/projects/demo-uniflow/databases/(default)/documents';
const auth = 'http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo-only';
const stamp = { timestampValue: '2027-01-02T01:00:00Z' };
const later = { timestampValue: '2027-01-02T02:00:00Z' };
function field(value) {
  if (value === null) return { nullValue: null };
  if (typeof value === 'string') return { stringValue: value };
  if (typeof value === 'boolean') return { booleanValue: value };
  if (typeof value === 'number') return Number.isInteger(value) ? { integerValue: String(value) } : { doubleValue: Number.isFinite(value) ? value : String(value) };
  return value;
}
async function account() {
  const res = await fetch(auth, { method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: `${crypto.randomUUID()}@example.test`, password: 'local-only-v2-37', returnSecureToken: true }) });
  assert.equal(res.status, 200);
  return res.json();
}
const a = await account();
const b = await account();
const root = `users/${a.localId}`;
let checks = 0;
async function request(path, who, method = 'GET', data) {
  return fetch(`${base}/${path}`, { method,
    headers: { 'Content-Type': 'application/json', ...(who ? { Authorization: `Bearer ${who.idToken}` } : {}) },
    body: data ? JSON.stringify({ fields: Object.fromEntries(Object.entries(data).map(([k,v]) => [k,field(v)])) }) : undefined });
}
async function check(path, who, method, data, expected) {
  const response = await request(path, who, method, data);
  assert.equal(response.status, expected, `${method} ${path.replace(a.localId, 'A')} expected ${expected}`);
  checks++;
}
const fullName = path => `projects/demo-uniflow/databases/(default)/documents/${path}`;
const write = (path, value) => ({
  update: { name: fullName(path), fields: Object.fromEntries(Object.entries(value).map(([k, v]) => [k, field(v)])) },
});
async function commit(who, writes, expected, label) {
  const response = await fetch(`${base}:commit`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${who.idToken}` },
    body: JSON.stringify({ writes }),
  });
  assert.equal(response.status, expected, label);
  checks++;
}
const deadline = { title: 'Workload', courseId: null, dueAt: stamp, dueDate: null,
  timezone: 'Asia/Ho_Chi_Minh', estimatedMinutes: 60, remainingMinutes: 40, importance: 3,
  status: 'OPEN', sourceType: 'PERSONAL', sourceId: null, version: 1, updatedAt: stamp };
const dl = `${root}/deadlines/v2`;
await check(dl, a, 'PATCH', deadline, 200);
await check(dl, a, 'GET', null, 200);
for (const who of [b, null]) {
  await check(dl, who, 'GET', null, 403);
  await check(dl, who, 'PATCH', { ...deadline, version: 2 }, 403);
  await check(dl, who, 'DELETE', null, 403);
}
const invalid = [
  { estimatedMinutes: 0 }, { estimatedMinutes: -1 }, { remainingMinutes: -1 },
  { importance: 0 }, { importance: 6 }, { importance: 1.5 }, { status: 'OVERDUE' },
  { estimatedMinutes: Infinity }, { remainingMinutes: Infinity }, { estimatedMinutes: NaN }, { remainingMinutes: NaN },
  { sourceType: 'UNKNOWN' }, { sourceId: '' }, { version: 2 }, { version: 0 },
  { version: '1' }, { title: ' ' }, { timezone: '' }, { dueAt: null },
  { dueDate: '2027-01-02' }, { dueAt: null, dueDate: '2027-02-29' },
  { dueAt: null, dueDate: '2027-13-01' }, { dueAt: 'wrong' },
  { courseId: 5 }, { updatedAt: 'wrong' }, { unexpected: true }, { completed: false },
];
for (const [i, patch] of invalid.entries()) await check(`${root}/deadlines/bad-${i}`, a, 'PATCH', { ...deadline, ...patch }, 403);
for (const key of Object.keys(deadline)) {
  const data = { ...deadline }; delete data[key];
  await check(`${root}/deadlines/missing-${key}`, a, 'PATCH', data, 403);
}
await check(`${root}/deadlines/date-only`, a, 'PATCH', { ...deadline, dueAt: null, dueDate: '2028-02-29' }, 200);
await check(dl, a, 'PATCH', { ...deadline, version: 2, updatedAt: later, status: 'DONE', remainingMinutes: 0 }, 200);
await check(dl, a, 'PATCH', { ...deadline, version: 2 }, 403);
await check(dl, a, 'PATCH', { ...deadline, version: 4 }, 403);
await check(dl, a, 'PATCH', { ...deadline, version: 3 }, 403); // timestamp regression
const legacy = { title: 'Legacy', timezone: 'UTC', dueAt: stamp, priority: 'HIGH', completed: false,
  requestId: 'legacy-request', createdAt: stamp, updatedAt: stamp };
await check(dl, a, 'PATCH', legacy, 403); // cannot downgrade V2
await check(`${root}/deadlines/legacy`, a, 'PATCH', legacy, 200);
await check(`${root}/deadlines/legacy`, a, 'PATCH', deadline, 200); // explicit migration
await check(`${root}/deadlines/legacy`, a, 'PATCH', legacy, 403);
await check(dl, a, 'DELETE', null, 200);
const event = { type: 'CLASS', title: 'Class', startAt: stamp, endAt: later,
  timezone: 'Asia/Ho_Chi_Minh', sourceType: 'TIMETABLE', sourceId: 'class-v2',
  semesterId: 'semester', courseId: 'course', weekday: 6, startMinute: 480,
  endMinute: 540, room: 'A1', effectiveFrom: '2027-01-02', effectiveUntil: '2027-02-02',
  repeatsWeekly: true, version: 1, createdAt: stamp, updatedAt: stamp };
const ep = `${root}/events/class-v2`;
await check(ep, a, 'PATCH', event, 200);
await check(ep, a, 'PATCH', { ...event, version: 2, startMinute: 1380, endMinute: 60 }, 403);
await check(ep, a, 'PATCH', { ...event, version: 2, endMinute: event.startMinute }, 403);
await check(ep, a, 'PATCH', { ...event, version: 2, endAt: { timestampValue: '2027-01-10T02:00:00Z' } }, 403);
await check(ep, a, 'PATCH', event, 403); // stale version
await check(ep, a, 'PATCH', { ...event, version: 2 }, 200);
const oldEvent = { ...event }; delete oldEvent.version;
await check(ep, a, 'PATCH', oldEvent, 403);
const cancel = { kind: 'CANCELLED', newStartAt: null, newEndAt: null, newRoom: null, note: null, updatedAt: stamp };
const ex = `${ep}/exceptions/2027-01-02`;
const marker = `${ep}/lifecycle/exception-history`;
await check(ex, a, 'PATCH', cancel, 403);
await commit(a, [write(marker, { registered: true }), write(ex, cancel)], 200, 'owner registers first exception atomically');
await check(ex, a, 'GET', null, 200);
for (const who of [b, null]) {
  await check(marker, who, 'GET', null, 403);
  await check(marker, who, 'PATCH', { registered: true }, 403);
}
await check(marker, a, 'DELETE', null, 403);
await check(marker, a, 'PATCH', { registered: false }, 403);
await commit(a, [{ delete: fullName(ep) }, write(ex, { ...cancel, updatedAt: later })], 403,
  'batch cannot delete a parent and update its exception');
await commit(a, [{ delete: fullName(ep) }, write(`${ep}/exceptions/2027-01-09`, cancel)], 403,
  'batch cannot delete a parent and create an exception');
const versionedNonClass = { type: 'EXAM', title: 'Exam', startAt: stamp, endAt: later,
  timezone: 'UTC', sourceType: 'EXTERNAL', sourceId: 'sample', version: 1, createdAt: stamp, updatedAt: stamp };
await commit(a, [write(ep, { ...versionedNonClass, version: 3 }), write(ex, cancel)], 403,
  'batch cannot change a CLASS with exception history into an exam');
await commit(a, [write(ep, { ...event, version: 3, effectiveFrom: '2027-01-09' }), write(ex, cancel)], 403,
  'batch validates the exception against the new effective dates');
await check(ep, a, 'PATCH', { ...event, version: 3, room: 'A2' }, 200);
for (const who of [b, null]) {
  await check(ex, who, 'GET', null, 403);
  await check(ex, who, 'PATCH', cancel, 403);
  await check(ex, who, 'DELETE', null, 403);
}
const modified = { ...cancel, kind: 'MODIFIED', newStartAt: stamp, newEndAt: later };
await check(ex, a, 'PATCH', modified, 200);
await check(ex, a, 'PATCH', { ...cancel, kind: 'MODIFIED', newRoom: 'B2' }, 200);
for (const patch of [{ kind: 'UNKNOWN' }, { newRoom: 'room' }, { newStartAt: stamp },
  { kind: 'MODIFIED' }, { kind: 'MODIFIED', newStartAt: later, newEndAt: stamp },
  { kind: 'MODIFIED', newStartAt: stamp, newEndAt: stamp }, { kind: 'MODIFIED', newRoom: ' ' },
  { note: 'x'.repeat(2001) }, { ownerUid: b.localId }, { updatedAt: 'wrong' }]) {
  await check(ex, a, 'PATCH', { ...cancel, ...patch }, 403);
}
for (const date of ['2027-02-30', 'not-a-date', '2026-12-31', '2027-03-01']) await check(`${ep}/exceptions/${date}`, a, 'PATCH', cancel, 403);
for (const key of Object.keys(cancel)) {
  const data = { ...cancel }; delete data[key];
  await check(ex, a, 'PATCH', data, 403);
}
await check(`${root}/events/missing/exceptions/2027-01-02`, a, 'PATCH', cancel, 403);
await check(`${root}/events/exam`, a, 'PATCH', { type: 'EXAM', title: 'Exam', startAt: stamp, endAt: later, timezone: 'UTC' }, 200);
await check(`${root}/events/exam/exceptions/2027-01-02`, a, 'PATCH', cancel, 403);
await check(ex, a, 'PATCH', { ...cancel, updatedAt: later }, 200);
await check(ex, a, 'PATCH', cancel, 403); // monotonic update time
await check(ep, a, 'DELETE', null, 200);
await check(ex, a, 'GET', null, 403);
await check(ex, a, 'PATCH', cancel, 403);
await check(ep, a, 'PATCH', event, 403);
await check(ex, a, 'DELETE', null, 200); // owner can clean up inaccessible orphan rows
await check(ep, a, 'PATCH', event, 403); // cleanup does not release the ID
const oldPath = `${root}/events/legacy-class`;
const oldClass = { ...oldEvent, sourceId: 'legacy-class' };
await check(oldPath, a, 'PATCH', oldClass, 200);
await check(oldPath, a, 'DELETE', null, 200);
await check(oldPath, a, 'PATCH', oldClass, 200); // no history marker, legacy behavior remains
for (const type of ['EXAM', 'MEETING', 'MAKEUP']) {
  const target = `${root}/events/${type.toLowerCase()}-v2`;
  const data = { ...versionedNonClass, type };
  await check(target, a, 'PATCH', data, 200);
  await check(target, a, 'PATCH', { ...data, version: 2, updatedAt: later }, 200);
  await check(target, b, 'PATCH', { ...data, version: 3 }, 403);
  await check(target, a, 'PATCH', { ...data, version: 3, updatedAt: later, unexpected: true }, 403);
}
await check(`${root}/events/class-v2/unreviewed/x`, a, 'PATCH', cancel, 403);
console.log(`V2 Academic Rules: ${checks} allow/deny checks passed on demo-uniflow.`);
