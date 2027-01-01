import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { createHash, generateKeyPairSync } from 'node:crypto';
import { execFileSync } from 'node:child_process';
import { parseArgs, externalFile, checkPrivateAcl, validateOrigins, prepareSecrets, selectMissing, withPrivateEnv, main } from './set-supabase-files-api-secrets.mjs';

const base = ['--project-ref','xcktvpzqjcianiszpfvo','--firebase-project','uniflow-dev-9100d'];
test('mode defaults to no write and rejects ambiguous flags or wrong targets', () => {
  assert.equal(parseArgs(base).apply, undefined);
  for (const extra of [['--apply','--dry-run'],['--debug'],['--apply','--apply']]) assert.throws(()=>parseArgs([...base,...extra]));
  assert.throws(()=>parseArgs(['--project-ref','sandbox','--firebase-project','uniflow-dev-9100d']));
});
test('origins reject injection, credentials, query and non-HTTPS', () => {
  for (const origin of ['https://ok.test\nKEY=x','http://ok.test','https://u:p@ok.test','https://ok.test?q=x','https://ok.test/path']) assert.throws(()=>validateOrigins(origin));
  assert.equal(validateOrigins('https://ok.test,https://ok.test'), 'https://ok.test');
});
test('real paths reject repository files including symlink aliases', () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(),'uniflow-path-test-'));
  try {
    const file=path.join(dir,'credential.json');fs.writeFileSync(file,'{}');
    assert.throws(()=>externalFile(file,[dir]));
    assert.equal(externalFile(file,[]),fs.realpathSync(file));
    assert.throws(()=>externalFile('relative.json',[]));
    const alias=path.join(dir,'alias');
    fs.symlinkSync(dir,alias,process.platform==='win32'?'junction':'dir');
    assert.throws(()=>externalFile(path.join(alias,'credential.json'),[dir]));
    fs.unlinkSync(alias);
  } finally { fs.rmSync(dir,{recursive:true}); }
});
test('broadly readable credential fixture is rejected before secret use', () => {
  const dir=fs.mkdtempSync(path.join(os.tmpdir(),'uniflow-acl-test-'));
  const file=path.join(dir,'fixture.txt');
  try {
    fs.writeFileSync(file,'not-a-real-secret',{mode:0o600});
    if(process.platform==='win32') execFileSync('icacls.exe',[file,'/grant','*S-1-1-0:(R)'],{stdio:'ignore'});
    else fs.chmodSync(file,0o644);
    assert.throws(()=>checkPrivateAcl(file),/INPUT_ACL_TOO_BROAD/);
  } finally {fs.rmSync(dir,{recursive:true});}
});
test('prepare validates key identity, parses BOM and rejects cron env injection without creating files', () => {
  const dir=fs.mkdtempSync(path.join(os.tmpdir(),'uniflow-secret-test-'));
  try {
    const sa=path.join(dir,'key.json'),cron=path.join(dir,'cron.txt');
    const { privateKey }=generateKeyPairSync('rsa',{modulusLength:2048});
    const account={type:'service_account',project_id:'uniflow-dev-9100d',client_email:'uniflow-edge-backend@uniflow-dev-9100d.iam.gserviceaccount.com',
      private_key_id:'abcdef1234',private_key:privateKey.export({type:'pkcs8',format:'pem'})};
    fs.writeFileSync(sa,'\uFEFF'+JSON.stringify(account));fs.writeFileSync(cron,'a'.repeat(64));
    const args={'service-account':sa,'cron-secret-file':cron,'web-origins':'https://ok.test'};
    const options={roots:[],acl:()=>{}};
    assert.equal(prepareSecrets(args,options).FIREBASE_PROJECT_ID,'uniflow-dev-9100d');
    fs.writeFileSync(cron,'a'.repeat(64)+'\nINJECT=bad');
    assert.throws(()=>prepareSecrets(args,options));
    fs.writeFileSync(cron,'a'.repeat(64));
    fs.writeFileSync(sa,JSON.stringify({...account,client_email:'other@example.test'}));
    assert.throws(()=>prepareSecrets(args,options));
    assert.throws(()=>prepareSecrets({...args,'cron-secret-file':path.join(dir,'missing')},options));
    assert.equal(fs.readdirSync(dir).length,2);
  } finally {fs.rmSync(dir,{recursive:true});}
});
test('existing equal secrets are preserved; conflicts fail closed and runtime keys never supplied', () => {
  const values={FIREBASE_PROJECT_ID:'uniflow-dev-9100d'};
  const existing={name:'FIREBASE_PROJECT_ID',digest:createHash('sha256').update(values.FIREBASE_PROJECT_ID).digest('hex')};
  assert.deepEqual(selectMissing(values,[existing]),{});
  assert.deepEqual(selectMissing(values,[{name:existing.name,value:existing.digest}]),{});
  assert.throws(()=>selectMissing(values,[{name:existing.name,value:'not-a-sha256-digest'}]));
  assert.deepEqual(selectMissing(values,[]),values);
  assert.throws(()=>selectMissing(values,[{...existing,digest:'other'}]));
  assert.throws(()=>selectMissing(values,{}));
});
test('private temp file is removed on success and callback failure; no values in filename', () => {
  let target;
  withPrivateEnv({UNIFLOW_CRON_SECRET:'fixture-only'}, file=>{
    target=file; assert.ok(!file.includes('fixture-only'));assert.equal(fs.readFileSync(file,'utf8'),'UNIFLOW_CRON_SECRET=fixture-only\n');
  });
  assert.equal(fs.existsSync(target),false);
  assert.throws(()=>withPrivateEnv({UNIFLOW_CRON_SECRET:'fixture-only'},file=>{target=file;throw Error('callback failed');}));
  assert.equal(fs.existsSync(target),false);
});
test('dry-run never invokes CLI/temp writer; apply needs exact approved SHA', () => {
  let cliCalls=0,tempCalls=0;
  const options={prepare:()=>({FIREBASE_PROJECT_ID:'uniflow-dev-9100d'}),runCli:()=>{cliCalls++;return '[]';},temp:()=>{tempCalls++;}};
  main(base,options);
  assert.equal(cliCalls,0);assert.equal(tempCalls,0);
  assert.throws(()=>main([...base,'--apply','--approved-sha','0'.repeat(40)],options));
  assert.equal(cliCalls,0);assert.equal(tempCalls,0);
});
