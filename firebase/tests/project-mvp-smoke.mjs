import assert from 'node:assert/strict';
import { randomUUID, createHash } from 'node:crypto';

// Local demo project only. No service account, Cloud project or deploy required.
const project = 'demo-uniflow';
const authBase = `http://${process.env.FIREBASE_AUTH_EMULATOR_HOST || '127.0.0.1:9099'}`;
const dbBase = `http://${process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8080'}/v1/projects/${project}/databases/(default)/documents`;
const functionsBase = 'http://127.0.0.1:5001/demo-uniflow/us-central1';
let checks = 0;
const ok = (value, message) => { assert.ok(value, message); checks++; };
async function account(name) {
  const response = await fetch(`${authBase}/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo-local-only`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: `${name}-${randomUUID()}@example.test`, password: '12345678', returnSecureToken: true })
  });
  assert.equal(response.status, 200); return response.json();
}
const owner = await account('project-owner');
const member = await account('project-member');
const outsider = await account('project-outsider');
const pid = randomUUID();
async function command(user, action, payload = {}, expected = null, projectId = pid, requestId = randomUUID(), callable = 'projectCommand') {
  const response = await fetch(`${functionsBase}/${callable}`, {
    method: 'POST', headers: { 'Content-Type': 'application/json', ...(user ? { Authorization: `Bearer ${user.idToken}` } : {}) },
    body: JSON.stringify({ data: { action, projectId, requestId, payload } })
  });
  const body = await response.json();
  if (expected) { assert.equal(body.error?.status, expected, JSON.stringify(body)); checks++; return; }
  assert.equal(body.error, undefined, JSON.stringify(body)); checks++; return body.result;
}
async function doc(path, user, method = 'GET', fields) {
  const response = await fetch(`${dbBase}/${path}`, { method, headers: { 'Content-Type': 'application/json',
    ...(user ? { Authorization: `Bearer ${user.idToken}` } : {}) }, body: fields ? JSON.stringify({ fields }) : undefined });
  return { status: response.status, body: await response.json() };
}
const p = `projects/${pid}`;
await command(null, 'createProject', { title: 'Denied' }, 'UNAUTHENTICATED');
await command(owner, 'createProject', { title: 'Invalid appearance', iconColor: '#ffffff' }, 'INVALID_ARGUMENT');
await command(owner, 'createProject', { title: 'Project MVP', description: 'Integration test', icon: 'book', iconColor: 'tertiary' });
ok((await doc(p, owner)).status === 200, 'owner can read');
ok((await doc(`${p}/members/${owner.localId}`, owner)).body.fields.role.stringValue === 'OWNER', 'owner membership created atomically');
ok((await doc(p, outsider)).status === 403, 'outsider cannot read project');
ok((await doc(`users/${owner.localId}/projectRefs/${pid}`, outsider)).status === 403, 'discovery index is private');
ok((await doc(p, owner, 'PATCH', { title: { stringValue: 'Client overwrite' } })).status === 403, 'direct client writes denied');
await command(outsider, 'createInvite', {}, 'PERMISSION_DENIED');
const inviteRequest = randomUUID();
const invite = await command(owner, 'createInvite', { hours: 24 }, null, pid, inviteRequest, 'createInvite');
const duplicateInvite = await command(owner, 'createInvite', { hours: 24 }, null, pid, inviteRequest);
ok(invite.code === duplicateInvite.code, 'invite retry returns same code');
await command(owner, 'createInvite', { hours: 48 }, 'INVALID_ARGUMENT', pid, inviteRequest);
await command(member, 'requestJoin', { code: invite.code }, null, '');
ok((await doc(p, member)).status === 403, 'pending join is not membership');
await command(member, 'requestJoin', { code: invite.code }, 'ALREADY_EXISTS', '');
await command(owner, 'respondInvite', { uid: member.localId, accept: true }, null, pid, randomUUID(), 'respondInvite');
ok((await doc(p, member)).status === 200, 'approved member can read project');
ok((await doc(`users/${member.localId}/projectRefs/${pid}`, member)).body.fields.icon.stringValue === 'book', 'new member sees the chosen icon');
await command(member, 'updateProject', { title: 'Forbidden', version: 1, icon: 'chart' }, 'PERMISSION_DENIED');
ok((await doc(`users/${member.localId}/projectRefs/${pid}`, member)).status === 200, 'approved project appears in member index');
await command(member, 'changeRole', { uid: member.localId, role: 'LEADER' }, 'PERMISSION_DENIED');
await command(owner, 'changeRole', { uid: owner.localId, role: 'MEMBER' }, 'INVALID_ARGUMENT');
const milestone = await command(owner, 'saveMilestone', { title: 'P0 demo', dueAt: Date.now() + 86400000 });
const taskRequest = randomUUID();
const taskPayload = { title: 'Build board', description: 'Nam MVP', priority: 'HIGH', status: 'TODO',
  estimatedHours: 3, dueAt: Date.now() - 60000, assigneeUid: member.localId, milestoneId: milestone.id,
  checklist: [{ title: 'Permission tests', done: false }] };
const task = await command(owner, 'saveTask', taskPayload, null, pid, taskRequest);
const retriedTask = await command(owner, 'saveTask', taskPayload, null, pid, taskRequest);
ok(task.id === retriedTask.id, 'task creation is idempotent');
await command(outsider, 'saveTask', { ...taskPayload, assigneeUid: outsider.localId }, 'PERMISSION_DENIED');
await command(owner, 'saveTask', { ...taskPayload, assigneeUid: outsider.localId }, 'INVALID_ARGUMENT');
await command(member, 'saveTask', { id: task.id, version: 1, status: 'DONE', checklist: [], title: 'Hijack' }, 'INVALID_ARGUMENT');
await command(member, 'saveTask', { id: task.id, version: 1, status: 'DONE', checklist: [{ title: 'Replaced', done: true }] }, 'INVALID_ARGUMENT');
await command(member, 'saveTask', { id: task.id, version: 1, status: 'DONE', checklist: [{ title: 'Permission tests', done: true }] });
const done = (await doc(`${p}/tasks/${task.id}`, owner)).body.fields;
ok(done.status.stringValue === 'DONE' && done.completedAt.timestampValue, 'assignee completion has server timestamp');
await command(owner, 'saveTask', { ...taskPayload, id: task.id, version: 1 }, 'ABORTED');
await command(owner, 'saveTask', { ...taskPayload, id: task.id, version: 2, status: 'IN_PROGRESS', dueAt: null });
const reopened = (await doc(`${p}/tasks/${task.id}`, member)).body.fields;
ok('nullValue' in reopened.completedAt, 'reopening clears completedAt');
ok(reopened.originalDueAt.timestampValue === done.originalDueAt.timestampValue, 'original deadline survives edits');
const logs = await doc(`${p}/activityLogs`, member);
ok(logs.body.documents.length === 3, 'create, completion and reopen each have exactly one history entry');
await command(owner, 'removeMember', { uid: member.localId }, 'FAILED_PRECONDITION');
await command(owner, 'deleteMilestone', { id: milestone.id, version: 1 }, 'FAILED_PRECONDITION');
await command(owner, 'changeRole', { uid: member.localId, role: 'LEADER' });
await command(member, 'changeRole', { uid: member.localId, role: 'MEMBER' }, 'PERMISSION_DENIED');
await command(member, 'saveMilestone', { title: 'Leader can plan', dueAt: null });
await command(member, 'deleteProject', { version: 1 }, 'PERMISSION_DENIED');
await command(owner, 'updateProject', { title: 'Changed icon', version: 1, icon: 'chart', iconColor: 'neutral' });
await command(owner, 'updateProject', { title: 'Renamed project', description: '', version: 2 });
const iconSummary = (await doc(`users/${member.localId}/projectRefs/${pid}`, member)).body.fields;
ok(iconSummary.icon.stringValue === 'chart' && iconSummary.iconColor.stringValue === 'neutral', 'older editor payload preserves appearance and member summaries');
ok((await doc(`users/${member.localId}/projectRefs/${pid}`, member)).body.fields.title.stringValue === 'Renamed project', 'member summary updates with project');
await command(outsider, 'requestJoin', { code: invite.code }, null, '');
await command(owner, 'respondInvite', { uid: outsider.localId, accept: false });
ok((await doc(p, outsider)).status === 403, 'rejected join remains denied');
const hash = createHash('sha256').update(invite.code).digest('hex');
const expired = await fetch(`${dbBase}/projectInviteCodes/${hash}?updateMask.fieldPaths=expiresAt`, {
  method: 'PATCH', headers: { Authorization: 'Bearer owner', 'Content-Type': 'application/json' },
  body: JSON.stringify({ fields: { expiresAt: { timestampValue: '2020-01-01T00:00:00Z' } } })
});
assert.equal(expired.status, 200);
await command(outsider, 'requestJoin', { code: invite.code }, 'NOT_FOUND', '');
await command(owner, 'deleteTask', { id: task.id, version: 3 });
await command(owner, 'deleteMilestone', { id: milestone.id, version: 1 });
await command(owner, 'saveTask', { ...taskPayload, id: task.id, version: 3 }, 'NOT_FOUND');
await command(owner, 'saveMilestone', { id: milestone.id, version: 1, title: 'Stale editor' }, 'NOT_FOUND');
await command(owner, 'removeMember', { uid: member.localId });
ok((await doc(p, member)).status === 403, 'removed member loses access');
ok((await doc(`users/${member.localId}/projectRefs/${pid}`, member)).status === 404, 'removed project is absent from member index');
await command(owner, 'deleteProject', { version: 3 });
ok((await doc(p, owner)).status === 403, 'deleted project is inaccessible');
ok((await doc(`users/${owner.localId}/projectRefs/${pid}`, owner)).status === 404, 'deleted project is absent from owner index');
await command(owner, 'createInvite', {}, 'NOT_FOUND');
const slotProject = randomUUID();
const slotPath = `projects/${slotProject}`;
const competing = await account('slot-competitor');
await command(owner, 'createProject', { title: 'Preassigned team', slots: [{}, { name: 'Reviewer', role: 'LEADER' }, {}] }, null, slotProject);
const slotInvite = await command(owner, 'createInvite', {}, null, slotProject);
const preview = await command(member, 'previewInvite', { code: slotInvite.code }, null, '');
ok(preview.requiresSlot && preview.slots.length === 3 && preview.slots[1].role === 'LEADER', 'invite previews numbered available placeholders');
ok((await doc(slotPath, member)).status === 403, 'preview does not grant project access');
await command(member, 'requestJoin', { code: slotInvite.code }, 'INVALID_ARGUMENT', '');
const slotTask = await command(owner, 'saveTask', {
  ...taskPayload, assigneeUid: null, assigneeSlotId: 'slot-1', milestoneId: null, checklist: []
}, null, slotProject);
await command(member, 'requestJoin', { code: slotInvite.code, slotId: 'slot-1' }, null, '');
await command(competing, 'requestJoin', { code: slotInvite.code, slotId: 'slot-1' }, null, '');
await command(owner, 'respondInvite', { uid: member.localId, accept: true }, null, slotProject);
await command(owner, 'respondInvite', { uid: competing.localId, accept: true }, 'FAILED_PRECONDITION', slotProject);
const updatedPreview = await command(competing, 'previewInvite', { code: slotInvite.code }, null, '');
ok(updatedPreview.slots.every(slot => slot.id !== 'slot-1'), 'occupied slot disappears from subsequent previews');
await command(competing, 'requestJoin', { code: slotInvite.code, slotId: 'slot-2' }, null, '');
await command(owner, 'respondInvite', { uid: competing.localId, accept: true }, null, slotProject);
const slotRole = async person => (await doc(`${slotPath}/members/${person.localId}`, owner)).body.fields.role.stringValue;
ok(await slotRole(competing) === 'LEADER', 'participant receives approved placeholder role');
await command(member, 'saveTask', { id: slotTask.id, version: 1, status: 'IN_PROGRESS', checklist: [] }, null, slotProject);
await command(competing, 'swapMemberSlots', { firstSlotId: 'slot-1', secondSlotId: 'slot-2', version: 3 }, 'PERMISSION_DENIED', slotProject);
await command(owner, 'swapMemberSlots', { firstSlotId: 'slot-1', secondSlotId: 'slot-2', version: 3 }, null, slotProject);
ok(await slotRole(member) === 'LEADER' && await slotRole(competing) === 'MEMBER', 'slot role follows the slot after swap');
ok((await doc(`users/${competing.localId}/projectRefs/${slotProject}`, competing)).body.fields.role.stringValue === 'MEMBER',
  'swapping updates the member index atomically');
const submit = { taskId: slotTask.id, version: 2, url: 'https://example.com/slot-work', note: 'Slot assignment' };
await command(member, 'submitTask', submit, 'PERMISSION_DENIED', slotProject, randomUUID(), 'projectP1Command');
await command(competing, 'submitTask', submit, null, slotProject, randomUUID(), 'projectP1Command');
await command(owner, 'saveMemberSlot', { version: 3, slotId: 'slot-1', name: 'Stale', role: 'MEMBER' }, 'ABORTED', slotProject);
await command(owner, 'saveMemberSlot', { version: 4, slotId: 'slot-1', name: 'Designer', role: 'LEADER' }, null, slotProject);
ok(await slotRole(competing) === 'LEADER', 'editing occupied slot updates occupant permissions');
await command(owner, 'leaveProject', { confirmed: true }, 'PERMISSION_DENIED', slotProject);
await command(member, 'leaveProject', {}, 'INVALID_ARGUMENT', slotProject);
await command(member, 'leaveProject', { confirmed: true }, null, slotProject);
ok((await doc(slotPath, member)).status === 403, 'self-leave revokes access');
ok((await doc(`users/${member.localId}/projectRefs/${slotProject}`, member)).status === 404, 'self-leave removes discovery reference');
const leavePreview = await command(member, 'previewInvite', { code: slotInvite.code }, null, '');
ok(leavePreview.slots.some(slot => slot.id === 'slot-2'), 'self-leave makes the former placeholder available');
const planId = randomUUID(), startAt = Date.now(), end = startAt + 10 * 86400000;
const weekly = {
  milestone: 'Weekly result', meetingTitle: 'Plan review', purpose: 'Discuss blockers and set the next priorities',
  tasks: [{ title: 'Write the report', description: 'Review the outline', assignee: 1, hours: 2 }]
};
const plan = {
  title: 'Blueprint', deadlineAt: end, icon: 'rocket', iconColor: 'teal',
  blueprint: { startAt, teamSize: 2, confirmed: true, slots: [{ name: 'Writer', role: 'MEMBER' }], weeks: [weekly, weekly] }
};
await command(owner, 'createProject', { ...plan, blueprint: { ...plan.blueprint, confirmed: false } }, 'INVALID_ARGUMENT', planId);
await command(owner, 'createProject', { ...plan, blueprint: { ...plan.blueprint, weeks: [weekly] } }, 'INVALID_ARGUMENT', planId);
const creationId = randomUUID();
await command(owner, 'createProject', plan, null, planId, creationId);
await command(owner, 'createProject', plan, null, planId, creationId);
const drafts = (await doc(`projects/${planId}/meetingPolls`, owner)).body.documents;
ok(drafts.length === 2 && drafts.every(row => row.fields.purpose.stringValue === weekly.purpose),
  'every week gets a proposed meeting and purpose; retry does not duplicate');
const tasks = (await doc(`projects/${planId}/tasks`, owner)).body.documents;
ok(tasks.length === 2 && tasks.every(row => row.fields.assigneeSlotId.stringValue === 'slot-1'),
  'blueprint tasks are linked to the preassigned placeholder');
const milestones = (await doc(`projects/${planId}/milestones`, owner)).body.documents;
ok(milestones.length === 2 && milestones.some(row => Date.parse(row.fields.dueAt.timestampValue) === end),
  'milestones run through final project deadline');
await command(owner, 'confirmMeeting', { pollId: 'plan-week-1', version: 1, optionIndex: 0 }, null, planId, randomUUID(), 'projectP1Command');
const meeting = (await doc(`projects/${planId}/meetings/plan-week-1`, owner)).body.fields;
ok(meeting.purpose.stringValue === weekly.purpose, 'meeting purpose survives poll confirmation');
await command(owner, 'updateMeetLink', { meetingId: 'plan-week-1', version: 1, purpose: 'Updated planning purpose' },
  null, planId, randomUUID(), 'projectP1Command');
ok((await doc(`projects/${planId}/meetings/plan-week-1`, owner)).body.fields.purpose.stringValue === 'Updated planning purpose',
  'purpose can be changed separately from the meeting link');
console.log(`Project MVP: ${checks} Emulator checks passed (auth, CRUD, membership, roles, idempotency, deadlines, history, privacy).`);
