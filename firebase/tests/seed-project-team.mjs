// Synthetic fixture for local Firebase or the explicitly selected TV3 sandbox.
import { randomBytes, randomUUID } from 'node:crypto';
import { createRequire } from 'node:module';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { homedir } from 'node:os';
import { join } from 'node:path';

const hostedProject = 'uniflow-test-c5cb2';
const args = process.argv.slice(2);
const hosted = args.length === 3 && args[0] === '--cloud' && args[1] === '--service-account';
if (args.length > 0 && !hosted) {
    throw new Error('Usage: node firebase/tests/seed-project-team.mjs [--cloud --service-account /private/admin.json]');
}
const project = hosted ? hostedProject : 'demo-uniflow';
const authBase = hosted ? 'https://identitytoolkit.googleapis.com/v1' : 'http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1';
const functionsBase = hosted
    ? 'https://qgliufjgjwnldktxftst.supabase.co/functions/v1/project-api'
    : 'http://127.0.0.1:5001/demo-uniflow/us-central1';
const projectId = randomUUID();
const hour = 60 * 60 * 1000;
const now = Date.now();

async function call(url, data, token) {
    const response = await fetch(url, {
        method: 'POST',
        redirect: 'error',
        signal: AbortSignal.timeout(30_000),
        headers: { 'Content-Type': 'application/json', ...(token && { Authorization: `Bearer ${token}` }) },
        body: JSON.stringify(data)
    });
    const result = await response.json();
    return { response, result };
}

async function hostedAccounts() {
    if (process.env.FIREBASE_AUTH_EMULATOR_HOST || process.env.FIRESTORE_EMULATOR_HOST) {
        throw new Error('Unset emulator host variables before seeding the Cloud sandbox.');
    }
    const credentials = JSON.parse(await readFile(args[2], 'utf8'));
    const android = JSON.parse(await readFile(new URL('../../android/app/google-services.json', import.meta.url), 'utf8'));
    if (credentials.type !== 'service_account' || credentials.project_id !== hostedProject ||
        android.project_info?.project_id !== hostedProject) {
        throw new Error('The Admin SDK and Android configuration must both match the TV3 sandbox.');
    }
    const client = android.client.find(c => c.client_info?.android_client_info?.package_name === 'vn.hcmus.uniflow');
    const apiKey = client?.api_key?.[0]?.current_key;
    if (!apiKey) throw new Error('Android Firebase API configuration missing.');

    const directory = join(homedir(), '.config', 'uniflow');
    const passwordFile = join(directory, 'p1-cloud-mock-password');
    await mkdir(directory, { recursive: true, mode: 0o700 });
    try {
        await writeFile(passwordFile, randomBytes(24).toString('hex') + '\n', { flag: 'wx', mode: 0o600 });
    } catch (error) {
        if (error.code !== 'EEXIST') throw error;
    }
    const password = (await readFile(passwordFile, 'utf8')).trim();
    if (!/^[a-f0-9]{48}$/.test(password)) throw new Error('Invalid hosted mock account password file.');
    const require = createRequire(new URL('../../functions/package.json', import.meta.url));
    const { cert, initializeApp } = require('firebase-admin/app');
    const { getAuth } = require('firebase-admin/auth');
    const auth = getAuth(initializeApp({ projectId: hostedProject, credential: cert(credentials) }));
    return { auth, apiKey, password };
}

async function account(role, cloud) {
    const email = `p1-${role}@example.test`;
    const data = { email, password: cloud?.password ?? '12345678', returnSecureToken: true };
    if (cloud) {
        const uid = `tv3-p1-mock-${role}`;
        try {
            try {
                const existing = await cloud.auth.getUser(uid);
                if (existing.email !== email || existing.disabled) throw new Error('account-mismatch');
            } catch (error) {
                if (error.code !== 'auth/user-not-found') throw error;
                await cloud.auth.createUser({ uid, email, password: cloud.password });
            }
        } catch (error) {
            throw new Error(`Unable to prepare Cloud mock account ${email} (${error.code ?? 'account-mismatch'})`);
        }
        const { response, result } = await call(`${authBase}/accounts:signInWithPassword?key=${encodeURIComponent(cloud.apiKey)}`, data);
        if (!response.ok || !result.idToken || result.localId !== uid) {
            throw new Error(`Cloud mock sign-in failed for ${email} (${result.error?.message ?? response.status})`);
        }
        console.log(`PASS Cloud Firebase sign-in for ${role}`);
        return result;
    }
    let { response, result } = await call(`${authBase}/accounts:signUp?key=demo-only`, data);
    if (!response.ok && result.error?.message === 'EMAIL_EXISTS') {
        ({ response, result } = await call(`${authBase}/accounts:signInWithPassword?key=demo-only`, data));
    }
    if (!response.ok || !result.idToken) throw new Error(`Unable to prepare demo account ${email}`);
    return result;
}

async function command(user, action, payload = {}, { p1 = false, target = projectId, expected } = {}) {
    const endpoint = p1 ? 'projectP1Command' : 'projectCommand';
    const { response, result } = await call(`${functionsBase}/${endpoint}`, {
        data: { action, payload, projectId: target, requestId: randomUUID() }
    }, user.idToken);
    if (expected && result.error?.status === expected) return;
    if (expected || !response.ok || result.error) {
        throw new Error(`${action}: ${result.error?.status ?? response.status} ${result.error?.message ?? ''}`);
    }
    return result.result;
}
const p1 = (user, action, payload) => command(user, action, payload, { p1: true });

if (!hosted) {
    const hub = await fetch('http://127.0.0.1:4400/emulators', { redirect: 'error', signal: AbortSignal.timeout(3000) });
    const services = await hub.json();
    if (!hub.ok || !['auth', 'firestore', 'functions'].every(name => services[name])) {
        throw new Error('Start the local demo Auth, Firestore and Functions services first.');
    }
}

const cloud = hosted ? await hostedAccounts() : null;
const [owner, leader, member, teammate, outsider] = await Promise.all(
    ['owner', 'leader', 'member', 'teammate', 'outsider'].map(role => account(role, cloud))
);
const title = `[P1 demo] Nhóm UniFlow · ${new Intl.DateTimeFormat('vi-VN', { dateStyle: 'short', timeStyle: 'short', timeZone: 'Asia/Ho_Chi_Minh' }).format(now)}`;
await command(owner, 'createProject', { title, description: 'Dữ liệu thử vai trò, review, tiến độ và lịch họp.', deadlineAt: now + 168 * hour });
const invite = await command(owner, 'createInvite', { hours: 24 });
for (const person of [leader, member, teammate]) {
    await command(person, 'requestJoin', { code: invite.code }, { target: '' });
    await command(owner, 'respondInvite', { uid: person.localId, accept: true });
}
await command(owner, 'changeRole', { uid: leader.localId, role: 'LEADER' });

const plan = await p1(owner, 'commitPlan', {
    confirmed: true,
    requirements: ['Giao diện dễ dùng', 'Có kiểm thử với nhiều vai trò'],
    deliverables: ['README và báo cáo', 'Bản demo Android'],
    milestones: [{ title: 'Chuẩn bị buổi demo', dueAt: now + 48 * hour }],
    tasks: [
        { title: 'Viết README', assigneeUid: member.localId, dueAt: now + 6 * hour, estimatedHours: 3 },
        { title: 'Chạy test phân quyền', assigneeUid: teammate.localId, dueAt: now + 12 * hour, estimatedHours: 5 },
        { title: 'Kiểm tra quy trình nộp bài', assigneeUid: member.localId, dueAt: now - 4 * hour, estimatedHours: 4 },
        { title: 'Chuẩn bị slide demo', assigneeUid: null, dueAt: now + 36 * hour, estimatedHours: 2 }
    ].map(task => ({ ...task, description: 'Task thử nghiệm nhóm', priority: 'MEDIUM', milestoneIndex: 0, checklist: [{ title: 'Kiểm tra kết quả', done: false }] }))
});
const [reviewTask, approvedTask, blockedTask] = plan.taskIds;
await command(owner, 'saveTask', {
    id: blockedTask, version: 1, title: 'Kiểm tra quy trình nộp bài', description: 'Đang chờ dữ liệu đầu vào',
    priority: 'HIGH', status: 'BLOCKED', assigneeUid: member.localId, dueAt: now - 4 * hour, estimatedHours: 4,
    checklist: [{ title: 'Kiểm tra kết quả', done: false }]
});
await p1(member, 'submitTask', { taskId: reviewTask, version: 1, url: 'https://example.com/readme', note: 'Bản chờ Leader duyệt' });
const submitted = await p1(teammate, 'submitTask', { taskId: approvedTask, version: 1, url: 'https://example.com/tests', note: 'Đã chạy test' });
await p1(leader, 'reviewSubmission', { submissionId: submitted.id, version: 1, approve: true, comment: 'Đã kiểm tra' });
await p1(member, 'addComment', { taskId: reviewTask, body: 'Nhờ Leader xem phần hướng dẫn cài đặt.' });
await p1(member, 'saveCapacity', { version: 0, skills: ['Kotlin', 'Compose'], availableHours: 3 });
await p1(teammate, 'saveCapacity', { version: 0, skills: ['Kiểm thử'], availableHours: 6 });
const startAt = now + 24 * hour;
const endAt = startAt + hour;
for (const person of [owner, leader, member]) {
    await p1(person, 'saveAvailability', {
        version: 0, consented: true, startAt, endAt: endAt + hour, intervals: [{ startAt, endAt }]
    });
}
const poll = await p1(owner, 'savePoll', {
    version: 0, title: 'Chốt giờ review demo',
    options: [{ startAt, endAt }, { startAt: endAt, endAt: endAt + hour }]
});
await p1(member, 'votePoll', { pollId: poll.id, choices: [0] });
await p1(leader, 'votePoll', { pollId: poll.id, choices: [0, 1] });
await p1(leader, 'saveResource', { version: 0, title: 'Tài liệu demo', url: 'https://example.com/docs', taskId: reviewTask });
await command(outsider, 'addComment', { taskId: reviewTask, body: 'Must be denied' }, { p1: true, expected: 'PERMISSION_DENIED' });

console.log(`Created ${title} (${project}/${projectId})`);
console.log(hosted
    ? 'Build the Cloud sandbox debug app with -PenableCloudMockAccounts=true to expose the role buttons.'
    : 'Use p1-owner, p1-leader, p1-member, p1-teammate and p1-outsider @example.test with the local demo password 12345678.');
console.log('Try pending/approved reviews, missing role, blocked/overdue/unassigned work, workloads, meeting votes, CSV, and delivery checklist.');
