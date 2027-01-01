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
  let checks = 0;
  const statusCheck = async (actualPromise, expected, msg) => {
    const res = await actualPromise;
    assert.equal(res.status, expected, msg);
    checks++;
  };
  await statusCheck(document(path, owner.idToken, 'PATCH', sampleEvent), 200, 'owner create valid CLASS');
  await statusCheck(document(path, owner.idToken), 200, 'owner read');
  await statusCheck(document(path, other.idToken), 403, 'cross-user read denied');
  await statusCheck(document(path, other.idToken, 'PATCH', sampleEvent), 403, 'cross-user write denied');
  await statusCheck(document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, endAt: timestamp('2026-12-07T00:30:00Z')
  }), 403, 'invalid interval denied');
  await statusCheck(document(`users/${owner.localId}/events/incomplete-class`, owner.idToken, 'PATCH',
    baseLegacyEvent), 403, 'incomplete CLASS denied for client writes');
  await statusCheck(document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, sourceId: string('wrong-id')
  }), 403, 'mismatched sourceId denied');
  await statusCheck(document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, weekday: integer(8)
  }), 403, 'invalid weekday denied');
  await statusCheck(document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, startMinute: integer(600), endMinute: integer(570)
  }), 403, 'inverted minutes denied');
  await statusCheck(document(path, owner.idToken, 'PATCH', {
    ...sampleEvent, repeatsWeekly: boolean(false)
  }), 403, 'one-time CLASS with mismatched dates denied');
  const classWithTsPath = `users/${owner.localId}/events/test-class-ts`;
  await statusCheck(document(classWithTsPath, owner.idToken, 'PATCH', {
    ...sampleEvent,
    sourceId: string('test-class-ts'),
    createdAt: timestamp('2026-12-17T00:00:00Z'),
    updatedAt: timestamp('2026-12-17T00:00:00Z')
  }), 200, 'CLASS event with createdAt and updatedAt allowed');
  await statusCheck(document(classWithTsPath, owner.idToken, 'DELETE'), 200, 'owner delete classWithTs');
  await statusCheck(document(`users/${owner.localId}/events/extra-class`, owner.idToken, 'PATCH', {
    ...sampleEvent, sourceId: string('extra-class'), unexpectedField: string('nope')
  }), 403, 'CLASS event with unexpected field denied');
  await statusCheck(document(`users/${owner.localId}/events/blank-class`, owner.idToken, 'PATCH', {
    ...sampleEvent, sourceId: string('blank-class'), title: string('   ')
  }), 403, 'CLASS event with whitespace-only title denied');
  await statusCheck(document(`users/${owner.localId}/events/bad-date-class`, owner.idToken, 'PATCH', {
    ...sampleEvent, sourceId: string('bad-date-class'), effectiveFrom: string('2026-02-31')
  }), 403, 'CLASS event with non-existent calendar date denied');

  const examPath = `users/${owner.localId}/events/test-exam`;
  await statusCheck(document(examPath, owner.idToken, 'PATCH', sampleExamEvent), 200, 'owner create EXAM');
  await statusCheck(document(examPath, owner.idToken, 'DELETE'), 200, 'owner delete EXAM');

  const legacyPath = `users/${owner.localId}/events/legacy-seeded`;
  await statusCheck(document(legacyPath, 'owner', 'PATCH', baseLegacyEvent), 200, 'admin seed legacy');
  await statusCheck(document(legacyPath, owner.idToken), 200, 'owner reads legacy');
  await statusCheck(document(legacyPath, other.idToken), 403, 'cross-user legacy read denied');
  await statusCheck(document(legacyPath, owner.idToken, 'DELETE'), 200, 'owner deletes legacy');

  const dl1 = `users/${owner.localId}/deadlines/dl-1`;
  const dl2 = `users/${owner.localId}/deadlines/dl-2`;

  await statusCheck(document(dl1, owner.idToken, 'PATCH', sampleDueAtDeadline), 200, 'owner create dueAt deadline');
  await statusCheck(document(dl2, owner.idToken, 'PATCH', sampleDueDateDeadline), 200, 'owner create dueDate deadline');
  await statusCheck(document(dl1, other.idToken), 403, 'cross-user deadline read denied');
  await statusCheck(document(dl1, other.idToken, 'PATCH', sampleDueAtDeadline), 403, 'cross-user deadline write denied');
  await statusCheck(document(`users/${owner.localId}/deadlines/dl-both`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, dueDate: string('2026-12-22')
  }), 403, 'deadline with both dueAt and dueDate denied');
  const { dueAt: _omittedDueAt, ...noDueDeadline } = sampleDueAtDeadline;
  await statusCheck(document(`users/${owner.localId}/deadlines/dl-none`, owner.idToken, 'PATCH',
    noDueDeadline), 403, 'deadline without dueAt or dueDate denied');
  await statusCheck(document(`users/${owner.localId}/deadlines/dl-prio`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, priority: string('URGENT')
  }), 403, 'invalid deadline priority denied');
  await statusCheck(document(`users/${owner.localId}/deadlines/dl-req`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, requestId: string('')
  }), 403, 'empty deadline requestId denied');
  await statusCheck(document(`users/${owner.localId}/deadlines/dl-extra`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, unexpectedField: string('blocked')
  }), 403, 'deadline with unexpectedField denied');
  await statusCheck(document(`users/${owner.localId}/deadlines/dl-blank-title`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, title: string('   ')
  }), 403, 'deadline with whitespace-only title denied');
  await statusCheck(document(`users/${owner.localId}/deadlines/dl-blank-req`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, requestId: string('  \t ')
  }), 403, 'deadline with whitespace-only requestId denied');
  await statusCheck(document(`users/${owner.localId}/deadlines/dl-blank-tz`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, timezone: string('   ')
  }), 403, 'deadline with whitespace-only timezone denied');
  await statusCheck(document(`users/${owner.localId}/deadlines/dl-blank-course`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, courseId: string('   ')
  }), 403, 'deadline with whitespace-only courseId denied');
  for (const invalidDate of ['2026-02-31', '2026-02-29', '2026-04-31', '2026-13-01']) {
    await statusCheck(document(`users/${owner.localId}/deadlines/dl-bad-${invalidDate}`, owner.idToken, 'PATCH', {
      ...sampleDueDateDeadline, dueDate: string(invalidDate)
    }), 403, `deadline with invalid calendar date ${invalidDate} denied`);
  }
  const dlLeap = `users/${owner.localId}/deadlines/dl-leap`;
  await statusCheck(document(dlLeap, owner.idToken, 'PATCH', {
    ...sampleDueDateDeadline, dueDate: string('2028-02-29')
  }), 200, 'deadline with leap-year 2028-02-29 allowed');
  const dlAug = `users/${owner.localId}/deadlines/dl-aug`;
  await statusCheck(document(dlAug, owner.idToken, 'PATCH', {
    ...sampleDueDateDeadline, dueDate: string('2026-08-09')
  }), 200, 'deadline with leading-zero 2026-08-09 allowed');
  await statusCheck(document(`users/${owner.localId}/deadlines/dl-inverted-ts`, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline, updatedAt: timestamp('2026-12-16T23:59:59Z')
  }), 403, 'deadline with updatedAt before createdAt denied');
  await statusCheck(document(dl1, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline,
    completed: boolean(true),
    updatedAt: timestamp('2026-12-17T01:00:00Z')
  }), 200, 'deadline update preserving createdAt allowed');
  await statusCheck(document(dl1, owner.idToken, 'PATCH', {
    ...sampleDueAtDeadline,
    createdAt: timestamp('2026-12-17T00:01:00Z'),
    updatedAt: timestamp('2026-12-17T02:00:00Z')
  }), 403, 'deadline update mutating createdAt denied');
  await statusCheck(document(dlLeap, owner.idToken, 'DELETE'), 200, 'owner delete dlLeap');
  await statusCheck(document(dlAug, owner.idToken, 'DELETE'), 200, 'owner delete dlAug');
  await statusCheck(document(dl1, owner.idToken, 'DELETE'), 200, 'owner delete dl1');
  await statusCheck(document(dl2, owner.idToken, 'DELETE'), 200, 'owner delete dl2');

  await statusCheck(document(`users/${owner.localId}/notifications/n1`, owner.idToken, 'PATCH', {
    type: string('TEST')
  }), 403, 'client notification write denied');
  await statusCheck(document(`users/${owner.localId}/unreviewed/x`, owner.idToken, 'PATCH', {
    value: string('blocked')
  }), 403, 'unknown collection denied');
  await statusCheck(document(`users/${owner.localId}/semesters/s1`, owner.idToken, 'PATCH', {
    label: string('Test')
  }), 200, 'owner semester write');
  await statusCheck(document(`users/${owner.localId}/semesters/s1`, other.idToken), 403,
    'cross-user semester read denied');
  await statusCheck(document(path, owner.idToken, 'DELETE'), 200, 'owner delete');
  // TV4 V2: exact private paths, current mapper compatibility, and canonical dates.
  // These checks intentionally use two real Auth Emulator accounts; no Admin bypass.
  const v2Base = `users/${owner.localId}`;
  function fsValue(x) {
    if (x === null) return { nullValue: null };
    if (x instanceof Date) return timestamp(x.toISOString());
    if (Array.isArray(x)) return { arrayValue: { values: x.map(fsValue) } };
    if (typeof x === 'string') return string(x);
    if (typeof x === 'boolean') return boolean(x);
    if (typeof x === 'number') {
      if (Number.isNaN(x)) return { doubleValue: 'NaN' };
      return Number.isInteger(x) ? integer(x) : { doubleValue: x };
    }
    return { mapValue: { fields: fsFields(x) } };
  }
  function fsFields(obj) {
    return Object.fromEntries(Object.entries(obj).map(([k,v]) => [k, fsValue(v)]));
  }
  const now = new Date('2026-12-30T00:00:00Z');
  const epoch = now.getTime();
  const writeV2 = (path, token, value) => document(path, token, 'PATCH', fsFields(value));
  const scenario = { name: 'Giả lập', courseScoreOverrides4: { CSC1000: 3.5 },
    simulatedGpa: 3.5, createdAtEpochMs: epoch, updatedAt: now };
  const policy = { retakePolicy: 'BEST', verifiedWithUniversity: false, updatedAt: now };
  const goal = { classification: 'GOOD', targetGpa: 3.2, totalRequiredCredits: 138, updatedAt: now };
  const curriculum = { major: 'CNTT', cohort: '2024', versionNumber: 1, sourceFileId: null,
    sourceType: 'CSV', retakePolicy: 'BEST', allowSplitCourseCredits: false,
    equivalences: [], blocks: [], items: [{ id: 'c1', code: 'CSC1000' }],
    confirmedAtEpochMs: epoch, updatedAt: now };
  const audit = { curriculumVersionId: 'v1', algorithmVersion: 'constrained-mrv-v2',
    allocationStatus: 'OPTIMAL', maxExpandedStates: 20000, maxTimeMs: 150,
    allocationResult: { CSC1000: 'b1' }, blockSummaries: [], unknownRules: [],
    computedAtEpochMs: epoch, updatedAt: now };
  const report = { title: 'Báo cáo', semesterRange: { fromSemesterId: 's1', toSemesterId: 's2' },
    fromSemester: 's1', toSemester: 's2', includedSections: ['SUMMARY'],
    includeSimulation: false, chartSelections: [], commentary: '', missingDataSnapshot: [],
    pageCount: 1, versionNumber: 1, createdAtEpochMs: epoch, updatedAt: now };
  const term = { rubricId: 'rubric_hcmus_v2', selfAssessedScore: 40, officialScore: null,
    maxTotal: 100, version: 1, updatedAt: now, semesterCode: 'HK1',
    studyScore: 10, communityScore: 20, movementScore: 10 };
  const entry = { termId: 't1', criterionId: 'c1_1', title: 'Hoạt động', points: 4.5,
    activityRefId: null, isOfficial: false, evidence: null, createdAtEpochMs: epoch, updatedAt: now };
  const docs = [
    ['gpaScenarios/v1', scenario, 'simulatedGpa', 4.1],
    ['gradingPolicies/default', policy, 'retakePolicy', 'INVALID'],
    ['gradingPolicies/goal', goal, 'targetGpa', 4.1],
    ['curricula/default/versions/v1', curriculum, 'versionNumber', 0],
    ['degreeAudits/a1', audit, 'algorithmVersion', 'other'],
    ['reportVersions/r1', report, 'pageCount', 0],
    ['conductTerms/t1', term, 'officialScore', 101],
    ['conductTerms/t1/entries/e1', entry, 'points', -1]
  ];
  for (const [path, data, invalidField, invalidValue] of docs) {
    const target = `${v2Base}/${path}`;
    const invalidTarget = target + '-invalid';
    // Goal has a fixed special ID; an invalid goal elsewhere must also be denied.
    await statusCheck(writeV2(target, owner.idToken, data), 200, `TV4 owner create ${path}`);
    const persisted = await document(target, owner.idToken);
    assert.equal(persisted.status, 200, `TV4 owner read persisted ${path}`);
    assert.ok((await persisted.json()).fields, `TV4 persisted payload ${path}`);
    checks++;
    await statusCheck(document(target, other.idToken), 403, `TV4 B cannot read A ${path}`);
    await statusCheck(writeV2(target, other.idToken, data), 403, `TV4 B cannot update A ${path}`);
    await statusCheck(document(target, other.idToken, 'DELETE'), 403, `TV4 B cannot delete A ${path}`);
    await statusCheck(writeV2(invalidTarget, other.idToken, data), 403, `TV4 B cannot create A ${path}`);
    await statusCheck(writeV2(invalidTarget, owner.idToken, { ...data, [invalidField]: invalidValue }), 403,
      `TV4 invalid ${invalidField} denied ${path}`);
    await statusCheck(writeV2(invalidTarget, owner.idToken, { ...data, extraField: true }), 403,
      `TV4 unexpected field denied ${path}`);
  }
  await statusCheck(writeV2(`${v2Base}/gradingPolicies/goal`, owner.idToken, { ...goal, targetGpa: 4.1 }),
    403, 'TV4 fixed goal invalid GPA denied');
  await statusCheck(writeV2(`${v2Base}/gpaScenarios/v1`, owner.idToken, { ...scenario, simulatedGpa: null }),
    200, 'TV4 missing GPA stays null');
  await statusCheck(writeV2(`users/${other.localId}/gpaScenarios/v1`, other.idToken, scenario),
    200, 'TV4 B owns same scenario ID independently');
  await statusCheck(document(`users/${other.localId}/gpaScenarios/v1`, owner.idToken), 403,
    'TV4 A cannot read B scenario');
  const { createdAtEpochMs: _scenarioEpoch, ...scenarioBase } = scenario;
  await statusCheck(writeV2(`${v2Base}/gpaScenarios/canonical`, owner.idToken, { ...scenarioBase, createdAt: now }),
    200, 'TV4 canonical timestamp accepted');
  await statusCheck(writeV2(`${v2Base}/gradingPolicies/v2`, owner.idToken,
    { ...policy, scaleTable: [], retakePolicy: 'LATEST' }), 200, 'TV4 canonical policy');
  await statusCheck(writeV2(`${v2Base}/conductTerms/t1/entries/nan`, owner.idToken, { ...entry, points: NaN }),
    403, 'TV4 NaN points denied');
  await statusCheck(writeV2(`${v2Base}/conductTerms/t1/entries/wrong-term`, owner.idToken,
    { ...entry, termId: 't2' }), 403, 'TV4 term identity mismatch denied');
  for (const [path, data] of docs.filter(([path]) =>
    path.startsWith('curricula/') || path.startsWith('degreeAudits/') || path.startsWith('reportVersions/'))) {
    await statusCheck(writeV2(`${v2Base}/${path}`, owner.idToken, data), 403,
      `TV4 immutable snapshot cannot overwrite ${path}`);
    await statusCheck(document(`${v2Base}/${path}`, owner.idToken, 'DELETE'), 403,
      `TV4 immutable snapshot cannot delete ${path}`);
  }
  await statusCheck(writeV2(`${v2Base}/curricula/default`, owner.idToken, { title: 'not-allowed' }), 403,
    'TV4 curriculum root write not granted');
  await statusCheck(writeV2(`${v2Base}/conductTerms/t1/unreviewed/x`, owner.idToken, { value: 'blocked' }),
    403, 'TV4 unreviewed nested path denied');
  await statusCheck(fetch(`${dbBase}/${v2Base}/reportVersions/r1`), 403, 'TV4 anonymous snapshot read denied');
  await statusCheck(document(`${v2Base}/gpaScenarios/v1`, owner.idToken, 'DELETE'), 200,
    'TV4 owner can delete scenario');
  await statusCheck(document(`${v2Base}/conductTerms/t1/entries/e1`, owner.idToken, 'DELETE'), 200,
    'TV4 owner can delete conduct entry');

  console.log(`Firestore Rules: ${checks} checks passed on demo-uniflow Emulator.`);
}
