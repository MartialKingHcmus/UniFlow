import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';

const hour = 3_600_000;
const day = 24 * hour;
const timeZone = 'Asia/Ho_Chi_Minh';
const scenarios = [
    { title: 'Mượn thiết bị phòng lab', course: 'Công nghệ phần mềm', icon: 'lab', color: 'teal',
        roles: ['Kiểm kê thiết bị', 'Luồng mượn trả', 'Kiểm thử và bàn giao', 'Tích hợp'], artifact: 'lab-inventory',
        idea: 'Làm app mượn thiết bị phòng lab với mã vật dụng, lịch mượn, trả và nhật ký sự cố. Demo bằng dữ liệu giả.' },
    { title: 'Bản đồ tiếp cận khuôn viên', course: 'Thiết kế tương tác', icon: 'compass', color: 'violet',
        roles: ['Khảo sát lối đi', 'Điều hướng bản đồ', 'Kiểm thử tiếp cận', 'Phỏng vấn'], artifact: 'campus-access',
        idea: 'Làm bản đồ khuôn viên giả lập chỉ đường tránh cầu thang, kèm trạng thái thang máy và kiểm thử độ tương phản.' },
    { title: 'Dashboard điện năng lớp học', course: 'Khai phá dữ liệu', icon: 'chart', color: 'gold',
        roles: ['Dữ liệu công tơ', 'Biểu đồ theo ngày', 'Kiểm thử cảnh báo', 'Báo cáo'], artifact: 'energy-dashboard',
        idea: 'Trực quan hóa số đo điện năng giả lập, phát hiện ngày bất thường và kiểm thử dữ liệu thiếu.' },
    { title: 'Thư viện bài tập theo tuần', course: 'Lập trình thiết bị di động', icon: 'book', color: 'blue',
        roles: ['Mô hình môn học', 'Tìm kiếm tài liệu', 'Kiểm thử tải xuống', 'Biên tập'], artifact: 'course-library',
        idea: 'Thiết kế thư viện bài tập mẫu theo môn, có tìm kiếm, phân loại, đánh dấu đã đọc và xuất danh sách.' },
    { title: 'Gian hàng trao đổi sách', course: 'Quản lý dự án', icon: 'target', color: 'orange',
        roles: ['Danh mục sách', 'Đăng ký đổi sách', 'Chạy thử gian hàng', 'Hậu cần'], artifact: 'book-exchange',
        idea: 'Làm bản thử nghiệm đăng ký gian hàng trao đổi sách, kiểm tra sách trùng và quản lý giới hạn số lượt đổi.' }
];

function pdf(label) {
    const stream = `BT /F1 16 Tf 36 96 Td (UniFlow fixture: ${label}) Tj ET\n`;
    const objects = [
        '<< /Type /Catalog /Pages 2 0 R >>',
        '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
        '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 570 144] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>',
        '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>',
        `<< /Length ${Buffer.byteLength(stream)} >>\nstream\n${stream}endstream`
    ];
    let body = '%PDF-1.4\n';
    const offsets = objects.map((object, index) => {
        const offset = Buffer.byteLength(body);
        body += `${index + 1} 0 obj\n${object}\nendobj\n`;
        return offset;
    });
    const xref = Buffer.byteLength(body);
    body += `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n`;
    for (const offset of offsets) body += `${String(offset).padStart(10, '0')} 00000 n \n`;
    return Buffer.from(body + `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF\n`);
}

export async function seedProjectScenarios({ accounts, command, hostedFile, ai, db, Timestamp }) {
    const results = await Promise.allSettled(scenarios.map((scenario, index) =>
        seedOne(scenario, index, { accounts, command, hostedFile, ai, db, Timestamp })));
    const complete = results.flatMap(result => result.status === 'fulfilled' ? [result.value] : []);
    console.table(complete);
    const failed = results.flatMap((result, index) => result.status === 'rejected'
        ? [`${scenarios[index].title}: ${result.reason.message}`] : []);
    if (failed.length) throw new Error(failed.join('\n'));
    return complete;
}

async function seedOne(scenario, index, { accounts, command, hostedFile, ai, db, Timestamp }) {
    const projectId = randomUUID();
    const [owner, leader, member, teammate, candidate] = accounts.map((_, offset) => accounts[(index + offset) % accounts.length]);
    const root = db.collection('projects').doc(projectId);
    const title = `[P1 Lab] ${scenario.title}`;
    const now = Date.now();
    const deadline = now + (index === 0 ? 5 : 11) * day;
    const localMidnight = Math.floor((now + 7 * hour) / day) * day - 7 * hour;
    const tomorrow = localMidnight + day;
    const call = (user, action, payload, expected) => command(user, action, payload, { target: projectId, expected });
    const p1 = (user, action, payload, expected) => command(user, action, payload, { target: projectId, p1: true, expected });
    const data = { title, deadlineAt: deadline, description: scenario.idea, courseName: scenario.course, icon: scenario.icon, iconColor: scenario.color };
    let blueprint;
    try {
        const draft = await ai(owner, 'draftNewProject', {
            title: scenario.title, deadlineAt: deadline, idea: scenario.idea, teamSize: 5, consent: true, clarify: false,
            context: 'Tất cả dữ liệu là minh họa. Cần một prototype, ca kiểm thử, tài liệu hướng dẫn và buổi demo nhóm.'
        });
        assert.equal(draft.slots.length, 4);
        assert.ok(draft.weeks.length > 0 && draft.ownerRole);
        blueprint = { ...draft, confirmed: true, ownerSlotId: 'slot-owner' };
    } catch (error) {
        console.log(`${scenario.artifact} uses manual fixtures: ${error.message}`);
    }
    const manualRoles = scenario.roles.map((name, slot) => ({ name, role: slot === 0 ? 'LEADER' : 'MEMBER' }));
    await call(owner, 'createProject', blueprint ? { ...data, blueprint } : { ...data, slots: manualRoles });
    console.log(`Created ${title} (${projectId})`);
    // Keep generated responsibilities and assign known permissions for each test role.
    const beforeJoin = (await root.get()).data();
    for (const slot of beforeJoin.slots.filter(slot => slot.id !== 'slot-owner')) {
        const role = slot.id === 'slot-1' ? 'LEADER' : 'MEMBER';
        if (slot.role !== role) {
            await call(owner, 'saveMemberSlot', { slotId: slot.id, name: slot.name, role, version: (await root.get()).get('version') });
        }
    }

    const invite = await call(owner, 'createInvite', { hours: 72 });
    const join = (person, slotId) => command(person, 'requestJoin', { code: invite.code, slotId }, { target: '' });
    for (const [offset, person] of [leader, member, teammate].entries()) {
        await join(person, `slot-${offset + 1}`);
        await call(owner, 'respondInvite', { uid: person.localId, accept: true });
    }
    if (index === 0 || index === 3) await join(candidate, 'slot-4');
    if (index === 1 || index === 4) {
        await join(candidate, 'slot-4');
        await call(owner, 'respondInvite', { uid: candidate.localId, accept: true });
        if (index === 1) await call(candidate, 'leaveProject', { confirmed: true });
    }

    const milestoneTitles = ['Bản demo đầu tiên', 'Kiểm chứng và bàn giao'];
    const tasks = await p1(owner, 'commitPlan', {
        confirmed: true,
        requirements: [scenario.idea, 'Phân biệt vai trò và giữ lịch sử nộp bài'],
        deliverables: ['Demo sử dụng dữ liệu giả', 'Kịch bản kiểm thử và tài liệu bàn giao'],
        milestones: milestoneTitles.map((title, n) => ({ title, dueAt: n === 0 ? tomorrow + 15 * hour : deadline - hour })),
        tasks: [
            ['Viết hướng dẫn chạy demo', member.localId, 26, 3, 'MEDIUM'],
            ['Chốt báo cáo kiểm thử', teammate.localId, 42, 5, 'HIGH'],
            ['Kiểm tra luồng còn thiếu', member.localId, -5, 6, 'HIGH'],
            ['Chạy lại ca lỗi khó nhất', member.localId, 31, 8, 'HIGH'],
            ['Chuẩn bị slide trình bày', null, 60, 2, 'LOW'],
            ['Đối chiếu tiêu chí nghiệm thu', leader.localId, 30, 4, 'HIGH'],
            ['Tập dượt thuyết trình', owner.localId, 72, 2, 'MEDIUM'],
            ['Gom phản hồi người dùng thử', null, 34, 2, 'LOW'],
            ['Kiểm tra trạng thái dữ liệu rỗng', teammate.localId, 55, 2, 'MEDIUM'],
            ['Rà lại phân quyền sửa dự án', leader.localId, 73, 4, 'HIGH'],
            ['Kiểm tra hiển thị khi phóng chữ', teammate.localId, null, 2, 'LOW'],
            ['Chuẩn bị video demo ngắn', owner.localId, 83, 3, 'MEDIUM']
        ].map(([title, assigneeUid, offset, estimatedHours, priority], n) => ({
            title, assigneeUid, ...(n === 7 ? { assigneeSlotId: 'slot-4' } : {}),
            milestoneIndex: n === 10 ? null : n < 7 ? 0 : 1, priority, estimatedHours,
            dueAt: offset == null ? null : now + offset * hour,
            description: `${scenario.title}. Lưu kết quả trong bình luận và ghi rõ dữ liệu minh họa đã dùng.`,
            checklist: ['Chuẩn bị dữ liệu mẫu', 'Chạy ca chính và một ca lỗi', 'Chụp hoặc ghi lại kết quả'].map(title => ({ title, done: false }))
        }))
    });
    const [pending, approved, blocked, revised, , active, done] = tasks.taskIds;
    for (const [id, status] of [[blocked, 'BLOCKED'], [active, 'IN_PROGRESS'], [done, 'DONE']]) {
        // Managers edit the whole task. Read its existing fields so the change preserves assignment, checklist and links.
        const { version, title, description, assigneeUid, milestoneId, dueAt, estimatedHours, priority, checklist } =
            (await root.collection('tasks').doc(id).get()).data();
        await call(owner, 'saveTask', { id, version, title, description, assigneeUid, milestoneId, dueAt: dueAt?.toMillis(),
            estimatedHours, priority, status, checklist: checklist.map((item, i) => ({ ...item, done: status === 'DONE' || i === 0 })) });
    }

    const fileName = `${scenario.artifact}-report.pdf`;
    const pdfId = await hostedFile(owner, fileName, pdf(scenario.artifact), projectId, 'application/pdf');
    const notesId = await hostedFile(leader, `${scenario.artifact}-notes.txt`,
        `${scenario.title}\n- Checklist bàn giao\n- Các ca kiểm thử đều dùng dữ liệu giả\n`, projectId);
    const resource = await p1(leader, 'saveResource', { version: 0, title: 'Báo cáo nhóm dạng PDF', documentId: pdfId, taskId: approved });
    await p1(leader, 'saveResource', { version: 0, title: 'Hướng dẫn viết báo cáo', url: 'https://www.markdownguide.org/basic-syntax/', taskId: pending });
    await p1(owner, 'saveResource', { version: 0, title: 'Ghi chú bàn giao', documentId: notesId });
    for (const [person, taskId, input] of [
        [member, pending, { url: 'https://example.com/quick-start', note: 'Bản 1, đang chờ review' }],
        [teammate, approved, { documentId: pdfId, note: 'Đính kèm báo cáo đã chạy đủ ca kiểm thử' }],
        [member, revised, { url: 'https://example.com/edge-cases', note: 'Đã thử ca lỗi ban đầu' }]
    ]) {
        const submission = await p1(person, 'submitTask', { taskId, version: 1, ...input });
        if (taskId !== pending) await p1(leader, 'reviewSubmission', { submissionId: submission.id, version: 1, approve: taskId === approved,
            comment: taskId === approved ? 'Đủ chứng cứ, duyệt.' : 'Bổ sung ảnh lỗi và các bước tái hiện.' });
    }
    if (index % 2 === 0) await p1(member, 'submitTask', { taskId: revised, version: 3, documentId: notesId, note: 'Bản 2 đã bổ sung bước tái hiện' });
    await p1(member, 'addComment', { taskId: pending, body: 'Nhờ Leader xem phần thiết lập trước khi chạy demo.' });
    await p1(leader, 'addComment', { taskId: pending, body: 'Mình sẽ kiểm tra trên thiết bị thật.' });
    await p1(owner, 'addComment', { taskId: blocked, body: 'Tạm chờ dữ liệu mock của buổi thử nghiệm.' });
    if (index < 3) await p1(candidate, 'addComment', { taskId: pending, body: 'Fixture for denial' }, 'PERMISSION_DENIED');

    await p1(leader, 'saveDeliverable', { version: 0, title: 'Kiểm tra đúng tên báo cáo', resourceId: resource.id, taskId: approved,
        expectedFileName: fileName, actualFileName: fileName, checked: true, externallySubmitted: index === 4 });
    await p1(owner, 'saveDeliverable', { version: 0, title: 'Nộp video demo lên cổng môn học', taskId: done,
        expectedFileName: 'demo-final.mp4', actualFileName: '', checked: false, externallySubmitted: false });
    await p1(owner, 'saveDeliverable', { version: 0, title: 'Soát tài liệu cài đặt trước khi bàn giao', taskId: pending,
        checked: false, externallySubmitted: false });

    for (const [person, availableHours, skills] of [
        [owner, 12, ['Quản lý dự án', 'Kotlin']], [leader, 9, ['Review', 'Thiết kế']],
        [member, 3, ['Kotlin', 'Viết tài liệu']], [teammate, 14, ['Kiểm thử', 'Compose']]
    ]) await p1(person, 'saveCapacity', { version: 0, availableHours, skills });
    const first = tomorrow + (10 + index % 2) * hour;
    const second = first + 2 * hour;
    await p1(owner, 'saveAvailability', { version: 0, consented: true, timeZone, windows: [
        { startAt: first - hour, endAt: second + 3 * hour, free: true }
    ] });
    await p1(member, 'saveAvailability', { version: 0, consented: true, timeZone, windows: [
        { startAt: first, endAt: first + hour, free: false }
    ] });
    await p1(leader, 'saveAvailability', { version: 0, consented: true, timeZone, windows: [
        { startAt: second, endAt: second + 2 * hour, free: true }
    ] });
    const poll = await p1(leader, 'savePoll', { version: 0, title: 'Bình chọn giờ chạy demo', purpose: 'Chọn khung có đủ nhóm và chốt thiết bị thử.',
        options: [{ startAt: first, endAt: first + hour }, { startAt: second, endAt: second + hour }] });
    await p1(member, 'votePoll', { pollId: poll.id, choices: [1] });
    await p1(teammate, 'votePoll', { pollId: poll.id, choices: [0, 1] });
    await p1(owner, 'createMeeting', { title: 'Rà các lỗi còn chặn demo', purpose: 'Kiểm tra trạng thái dữ liệu thiếu và quyết định người xử lý.',
        startAt: index % 2 === 0 ? first : second, endAt: (index % 2 === 0 ? first : second) + hour });

    // A historical fixture is limited to this newly created sandbox project. The public API accepts future meetings only.
    const pastMeetingId = 'fixture-kickoff';
    await root.collection('meetings').doc(pastMeetingId).create({
        title: 'Họp khởi động đã diễn ra', purpose: 'Chốt phạm vi demo, phân công và mở các việc đầu tiên.',
        startAt: Timestamp.fromMillis(now - 28 * hour), endAt: Timestamp.fromMillis(now - 27 * hour),
        meetUrl: null, confirmedByUid: owner.localId, createdAt: Timestamp.fromMillis(now - 2 * day), version: 1
    });
    const transcript = 'Nhóm thảo luận cách dùng dữ liệu giả. Vấn đề còn mở là thiếu ca kiểm thử mạng yếu. Nhóm thống nhất dùng dữ liệu giả trong toàn bộ buổi demo. Việc cần làm là Viết ca kiểm thử mạng yếu.';
    let minuteDraft;
    if (index === 0 || index === 4) {
        try {
            minuteDraft = (await ai(leader, 'draftMeetingMinutes', { projectId, meetingId: pastMeetingId, sourceText: transcript, consent: true })).draft;
        } catch (error) {
            console.log(`Minutes AI fallback for ${scenario.artifact}: ${error.message}`);
        }
    }
    const lines = (field, fallback) => minuteDraft?.[field]?.map(item => item.title).filter(Boolean) ?? fallback;
    await p1(leader, 'publishMinutes', { meetingId: pastMeetingId, version: 0, confirmed: true, minutes: {
        topics: lines('topics', ['Dùng dữ liệu giả cho demo']),
        openIssues: lines('openIssues', ['Thiếu ca kiểm thử ở mạng yếu']),
        decisions: lines('decisions', ['Dùng dữ liệu giả trong toàn bộ buổi demo']),
        actionItems: [{ title: 'Viết ca kiểm thử mạng yếu', assigneeUid: teammate.localId, dueAt: now + 48 * hour }]
    } });

    const collectionNames = ['tasks', 'milestones', 'meetings', 'meetingPolls', 'documents', 'submissions', 'resources', 'deliverables', 'joinRequests', 'members'];
    const snapshots = await Promise.all(collectionNames.map(collection => root.collection(collection).get()));
    assert.ok(snapshots[0].size >= 12 && snapshots[4].docs.every(doc => doc.get('status') === 'READY'));
    assert.equal((await root.collection('meetingMinutes').doc(pastMeetingId).get()).exists, true);
    return { projectId, title, owner: owner.localId.replace('tv3-p1-mock-', ''), ai: !!blueprint, aiMinutes: !!minuteDraft,
        ...Object.fromEntries(collectionNames.map((key, offset) => [key, snapshots[offset].size])) };
}
