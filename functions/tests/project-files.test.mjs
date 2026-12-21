import test from 'node:test';
import assert from 'node:assert/strict';
import {validateProjectFile, MAX_PROJECT_FILE_BYTES} from '../lib/project/files.js';

const good = {fileName:'Đề bài.pdf',mimeType:'application/pdf',sizeBytes:100,sha256:'a'.repeat(64)};
test('project files reject unsafe names, unsupported MIME and mismatched extensions',()=>{
  assert.deepEqual(validateProjectFile(good),good);
  for(const fileName of ['../brief.pdf','x/brief.pdf','x\\brief.pdf','brief.pdf\n','pdf','brief.exe',' brief.pdf'])
    assert.throws(()=>validateProjectFile({...good,fileName}), e=>e.code==='invalid-argument');
  assert.throws(()=>validateProjectFile({...good,mimeType:'text/html'}));
});
test('project file size and checksum are bounded before any object I/O',()=>{
  for(const sizeBytes of [0,-1,NaN,Infinity,1.5,MAX_PROJECT_FILE_BYTES,MAX_PROJECT_FILE_BYTES+1])
    assert.throws(()=>validateProjectFile({...good,sizeBytes}));
  for(const sha256 of ['', 'A'.repeat(64), 'a'.repeat(63), 'a'.repeat(65), null])
    assert.throws(()=>validateProjectFile({...good,sha256}));
  assert.equal(validateProjectFile({...good,sizeBytes:MAX_PROJECT_FILE_BYTES-1}).sizeBytes,MAX_PROJECT_FILE_BYTES-1);
});
