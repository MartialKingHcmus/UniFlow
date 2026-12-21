import assert from 'node:assert/strict';
import {randomUUID,createHash} from 'node:crypto';

// Local synthetic fixtures only. No Cloud requests or real files.
const project='demo-uniflow', base=`http://127.0.0.1:5001/${project}/us-central1`;
const storage=`http://127.0.0.1:9199/v0/b/${project}.appspot.com/o`;
const pid=randomUUID(), documentId=randomUUID(), body=Buffer.from('%PDF-1.4 synthetic project attachment');
const input={fileName:'brief.pdf',mimeType:'application/pdf',sizeBytes:body.length,sha256:createHash('sha256').update(body).digest('hex')};
let checks=0;
async function account(){const r=await fetch('http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo-only',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({email:`files-${randomUUID()}@example.test`,password:'Local-test-123!',returnSecureToken:true})});assert.equal(r.status,200);return r.json();}
const owner=await account(), member=await account(), outsider=await account(), leader=await account();
async function call(user,name,data,error){
 const response=await fetch(`${base}/${name}`,{method:'POST',headers:{'Content-Type':'application/json',...(user?{Authorization:`Bearer ${user.idToken}`}:{})},body:JSON.stringify({data})});
 const result=await response.json();
 if(error)assert.equal(result.error?.status,error,JSON.stringify(result));
 else assert.equal(result.error,undefined,JSON.stringify(result));
 checks++;return result.result;
}
const cmd=(user,action,extra={},error)=>call(user,'projectFileCommand',{projectId:pid,documentId,action,...extra},error);
const p0=(action,payload={})=>call(owner,'projectCommand',{projectId:pid,action,payload,requestId:randomUUID()});
await p0('createProject',{title:'Storage integration fixture',description:''});
const invite=await p0('createInvite');
await call(member,'projectCommand',{projectId:'',action:'requestJoin',payload:{code:invite.code},requestId:randomUUID()});
await p0('respondInvite',{uid:member.localId,accept:true});
const path=`projects/${pid}/documents/${documentId}/${input.fileName}`;
const stagingPath=`projectUploads/${pid}/${documentId}/${input.fileName}`;
const download=user=>fetch(`${base}/projectFileDownload?projectId=${pid}&documentId=${documentId}`,{headers:user?{Authorization:`Bearer ${user.idToken}`}:{}});
async function upload(user,bytes=body,mime=input.mimeType,filePath=stagingPath){
 const boundary='uniflow-project-file-test';
 const payload=Buffer.concat([Buffer.from(`--${boundary}\r\nContent-Type: application/json; charset=utf-8\r\n\r\n${JSON.stringify({name:filePath,contentType:mime})}\r\n--${boundary}\r\nContent-Type: ${mime}\r\n\r\n`),bytes,Buffer.from(`\r\n--${boundary}--`)]);
 return fetch(`${storage}?name=${encodeURIComponent(filePath)}`,{method:'POST',headers:{Authorization:`Bearer ${user.idToken}`,'Content-Type':`multipart/related; boundary=${boundary}`,'X-Goog-Upload-Protocol':'multipart'},body:payload});
}
async function status(response,expected,label){assert.equal(response.status,expected,label);checks++;}
await cmd(null,'prepare',{file:input},'UNAUTHENTICATED');
await cmd(outsider,'prepare',{file:input},'PERMISSION_DENIED');
await cmd(member,'prepare',{file:input},'PERMISSION_DENIED');
await status(await upload(owner),403,'no upload without reserved metadata');
await cmd(owner,'prepare',{file:input});
await cmd(owner,'prepare',{file:input}); // same document ID, idempotent reservation
await cmd(owner,'prepare',{file:{...input,sizeBytes:input.sizeBytes+1}},'INVALID_ARGUMENT');
await status(await upload(member),403,'ordinary member cannot upload');
await status(await upload(owner,body,'text/plain'),403,'MIME mismatch denied');
const uploaded = await upload(owner);
await status(uploaded,200,'reserved owner upload accepted');
const downloadToken = (await uploaded.json()).downloadTokens;
await status(await upload(owner),403,'object overwrite denied');
await cmd(owner,'finalize');
await cmd(owner,'finalize'); // idempotent READY
if(downloadToken) await status(await fetch(`${storage}/${encodeURIComponent(stagingPath)}?alt=media&token=${downloadToken}`),403,'temporary bearer token no longer grants access on READY');
await status(await fetch(`http://127.0.0.1:9199/storage/v1/b/${project}.appspot.com/o/${encodeURIComponent(stagingPath)}`),404,'temporary upload object removed');
await status(await fetch(`${storage}/${encodeURIComponent(path)}?alt=media`,{headers:{Authorization:`Bearer ${member.idToken}`}}),403,'published object cannot mint SDK bearer tokens');
await status(await download(member),200,'member authenticated download');
await status(await download(outsider),403,'outsider download denied');
await status(await download(null),401,'anonymous download denied');
await p0('removeMember',{uid:member.localId});
await status(await download(member),403,'removed member loses download access');
await cmd(outsider,'delete',{},'PERMISSION_DENIED');
await cmd(owner,'delete'); await cmd(owner,'delete');
await status(await download(owner),404,'deleted metadata denies client download');
await status(await fetch(`http://127.0.0.1:9199/storage/v1/b/${project}.appspot.com/o/${encodeURIComponent(path)}`),404,'object removed from local Admin object API');
await cmd(owner,'prepare',{file:input});
await status(await upload(owner,Buffer.alloc(body.length,65)),200,'same size wrong content uploaded');
await cmd(owner,'finalize',{},'INVALID_ARGUMENT');
await cmd(owner,'delete');
const leaderInvite=await p0('createInvite');
await call(leader,'projectCommand',{projectId:'',action:'requestJoin',payload:{code:leaderInvite.code},requestId:randomUUID()});
await p0('respondInvite',{uid:leader.localId,accept:true});
await p0('changeRole',{uid:leader.localId,role:'LEADER'});
const leaderDoc=randomUUID(), leaderPath=`projectUploads/${pid}/${leaderDoc}/${input.fileName}`;
await cmd(leader,'prepare',{documentId:leaderDoc,file:input});
await status(await upload(leader,body,input.mimeType,leaderPath),200,'leader upload accepted');
await cmd(leader,'finalize',{documentId:leaderDoc});
await p0('changeRole',{uid:leader.localId,role:'MEMBER'});
await cmd(leader,'delete',{documentId:leaderDoc},'PERMISSION_DENIED');
await cmd(owner,'delete',{documentId:leaderDoc});
await p0('changeRole',{uid:leader.localId,role:'LEADER'});
await cmd(leader,'prepare',{documentId:leaderDoc,file:input});
await p0('changeRole',{uid:leader.localId,role:'MEMBER'});
await status(await upload(leader,body,input.mimeType,leaderPath),403,'demoted leader cannot finish pending upload');
await cmd(leader,'finalize',{documentId:leaderDoc},'PERMISSION_DENIED');
await cmd(owner,'delete',{documentId:leaderDoc});
await cmd(owner,'prepare',{file:input});
await p0('deleteProject',{version:1});
await status(await upload(owner),403,'deleted project rejects pending upload');
await cmd(owner,'finalize',{},'NOT_FOUND');
console.log(`Project files: ${checks} Emulator checks passed.`);
