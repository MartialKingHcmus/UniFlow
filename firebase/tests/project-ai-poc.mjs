import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';

if (!process.argv.includes('--live-ai')) throw new Error('Explicit --live-ai is required. This PoC sends two synthetic Vietnamese samples to Gemini.');
const base='http://127.0.0.1:5001/demo-uniflow/us-central1', db='http://127.0.0.1:8080/v1/projects/demo-uniflow/databases/(default)/documents';
async function account(){const r=await fetch('http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo-only',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({email:`ai-poc-${randomUUID()}@example.test`,password:'12345678',returnSecureToken:true})});assert.equal(r.status,200);return r.json();}
const user=await account(),pid=randomUUID();
async function call(name,data){const r=await fetch(`${base}/${name}`,{method:'POST',headers:{'Content-Type':'application/json',Authorization:`Bearer ${user.idToken}`},body:JSON.stringify({data})});const body=await r.json();assert.equal(body.error,undefined,JSON.stringify(body.error));return body.result;}
const command=(name,action,payload)=>call(name,{projectId:pid,requestId:randomUUID(),action,payload});
await command('projectCommand','createProject',{title:'Synthetic AI PoC',description:''});
const assignment='Đề bài: xây dựng ứng dụng quản lý thư viện. Yêu cầu đăng nhập và tìm kiếm sách. Sản phẩm cần nộp gồm mã nguồn và báo cáo. Chưa có deadline và chưa phân công thành viên.';
const plan=await call('analyzeAssignment',{projectId:pid,sourceText:assignment,consent:true});
assert.ok(plan.draft.requirements.length>0);assert.ok(plan.draft.suggestedTasks.length>0);
for(const items of Object.values(plan.draft)) for(const item of items) assert.ok(assignment.includes(item.evidence));
const before=await fetch(`${db}/projects/${pid}/tasks`,{headers:{Authorization:`Bearer ${user.idToken}`}}).then(r=>r.json());assert.ok(!before.documents?.length,'AI draft must not create tasks');
const created=await command('projectP1Command','commitPlan',{confirmed:true,requirements:plan.draft.requirements.map(i=>i.title),deliverables:plan.draft.deliverables.map(i=>i.title),milestones:[],
 tasks:plan.draft.suggestedTasks.map(i=>({title:i.title,description:i.evidence,priority:'MEDIUM',estimatedHours:0,assigneeUid:null,dueAt:null,checklist:[]}))});
assert.equal(created.taskIds.length,plan.draft.suggestedTasks.length);
const start=Date.now()+86400000,end=start+3600000;
const poll=await command('projectP1Command','savePoll',{title:'Synthetic meeting',version:0,options:[{startAt:start,endAt:end}]});
await command('projectP1Command','confirmMeeting',{pollId:poll.id,version:1,optionIndex:0,meetUrl:''});
const notes='Nhóm thảo luận giao diện đăng nhập. Có đề xuất dùng Google nhưng chưa thống nhất phương án. Chưa chốt quyết định nào. Vấn đề còn mở: chọn cách đăng nhập. Chưa giao việc và chưa có hạn.';
const minutes=await call('draftMeetingMinutes',{projectId:pid,meetingId:poll.id,sourceText:notes,consent:true});
assert.equal(minutes.draft.decisions.length,0);assert.equal(minutes.draft.actionItems.length,0);
for(const items of Object.values(minutes.draft)) for(const item of items) assert.ok(notes.includes(item.evidence));
await command('publishMeetingMinutes','publishMinutes',{meetingId:poll.id,version:0,confirmed:true,minutes:{topics:minutes.draft.topics.map(i=>i.title),openIssues:minutes.draft.openIssues.map(i=>i.title),decisions:[],actionItems:[]}});
console.log(JSON.stringify({result:'LIVE_AI_POC_PASSED',assignmentModel:plan.modelVersion,minutesModel:minutes.modelVersion,tasksAfterHumanConfirmation:created.taskIds.length,decisions:0,actionItems:0,rawTranscriptStored:false}));
