import test from 'node:test';
import assert from 'node:assert/strict';

import { DOCUMENT_LIMITS, DOCUMENT_STATUS, ERROR_CODES } from '../public/js/config.js';
import {
  buildStoragePath,
  formatFileSize,
  getFileCategory,
  validateUploadFile,
} from '../public/js/validator.js';
import { createAuthService } from '../public/js/auth.js';
import { createDocumentService } from '../public/js/documents.js';
import { createUploaderService, UPLOAD_TASK_STATE } from '../public/js/uploader.js';

function memoryStorage() {
  const map = new Map();
  return {
    getItem: (k) => (map.has(k) ? map.get(k) : null),
    setItem: (k, v) => map.set(k, String(v)),
    removeItem: (k) => map.delete(k),
  };
}

const PDF_MAGIC = new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x37]);
const PNG_MAGIC = new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
const JPEG_MAGIC = new Uint8Array([0xff, 0xd8, 0xff, 0xe0]);
const TEXT_BYTES = new Uint8Array([0x48, 0x65, 0x6c, 0x6c, 0x6f]);

test('validateUploadFile: rejects empty name, forbidden chars, 0 bytes, oversize, unsupported MIME', () => {
  const emptyName = validateUploadFile({
    fileName: '   ',
    mimeType: 'text/plain',
    sizeBytes: 100,
  });
  assert.equal(emptyName.ok, false);
  assert.equal(emptyName.code, ERROR_CODES.INVALID_ARGUMENT);

  const badChars = validateUploadFile({
    fileName: 'chuong/01?.pdf',
    mimeType: 'application/pdf',
    sizeBytes: 100,
    headBytes: PDF_MAGIC,
  });
  assert.equal(badChars.ok, false);
  assert.equal(badChars.code, ERROR_CODES.INVALID_ARGUMENT);

  const zeroSize = validateUploadFile({
    fileName: 'empty.txt',
    mimeType: 'text/plain',
    sizeBytes: 0,
  });
  assert.equal(zeroSize.ok, false);

  const oversize = validateUploadFile({
    fileName: 'huge.pdf',
    mimeType: 'application/pdf',
    sizeBytes: DOCUMENT_LIMITS.MAX_SIZE_BYTES + 1,
    headBytes: PDF_MAGIC,
  });
  assert.equal(oversize.ok, false);
  assert.match(oversize.message, /25\.0 MB/);

  const unsupported = validateUploadFile({
    fileName: 'malware.exe',
    mimeType: 'application/x-msdownload',
    sizeBytes: 1024,
  });
  assert.equal(unsupported.ok, false);
});

test('validateUploadFile: checks magic bytes for PDF/PNG/JPEG and accepts valid files', () => {
  const spoofedPdf = validateUploadFile({
    fileName: 'fake.pdf',
    mimeType: 'application/pdf',
    sizeBytes: 512,
    headBytes: TEXT_BYTES,
  });
  assert.equal(spoofedPdf.ok, false);
  assert.equal(spoofedPdf.code, ERROR_CODES.INVALID_ARGUMENT);

  const spoofedPng = validateUploadFile({
    fileName: 'fake.png',
    mimeType: 'image/png',
    sizeBytes: 512,
    headBytes: JPEG_MAGIC,
  });
  assert.equal(spoofedPng.ok, false);

  const validPdf = validateUploadFile({
    fileName: 'Chapter_01.pdf',
    mimeType: 'application/pdf',
    sizeBytes: 2048,
    headBytes: PDF_MAGIC,
  });
  assert.equal(validPdf.ok, true);
  assert.equal(validPdf.normalizedMime, 'application/pdf');

  const validPng = validateUploadFile({
    fileName: 'diagram.png',
    mimeType: 'image/png',
    sizeBytes: 4096,
    headBytes: PNG_MAGIC,
  });
  assert.equal(validPng.ok, true);

  const validJpg = validateUploadFile({
    fileName: 'photo.jpg',
    mimeType: 'image/jpeg',
    sizeBytes: 4096,
    headBytes: JPEG_MAGIC,
  });
  assert.equal(validJpg.ok, true);

  // Extension fallback when browser omits MIME for .docx
  const validDocxFallback = validateUploadFile({
    fileName: 'Bao_cao.docx',
    mimeType: '',
    sizeBytes: 12000,
  });
  assert.equal(validDocxFallback.ok, true);
  assert.equal(
    validDocxFallback.normalizedMime,
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  );
});

test('formatFileSize, getFileCategory, and buildStoragePath follow spec', () => {
  assert.equal(formatFileSize(49), '49 B');
  assert.equal(formatFileSize(1536), '1.5 KB');
  assert.equal(formatFileSize(25 * 1024 * 1024), '25.0 MB');

  assert.equal(getFileCategory('application/pdf', 'a.pdf').label, 'PDF');
  assert.equal(getFileCategory('image/png', 'a.png').label, 'Ảnh');
  assert.equal(getFileCategory('text/plain', 'a.txt').label, 'Văn bản');
  assert.equal(getFileCategory('', 'a.docx').label, 'Khác');

  assert.equal(
    buildStoragePath('mock_uid_an', 'doc_001', 'Chapter_04.PDF'),
    'users/mock_uid_an/documents/doc_001/original.pdf',
  );
});

test('authService: mock signIn, quick UID login, and signOut', async () => {
  const auth = createAuthService({ useMock: true, storage: memoryStorage() });
  assert.equal(auth.getCurrentUser(), null);

  const badEmail = await auth.signIn({ email: 'not-an-email', password: '1234' });
  assert.equal(badEmail.ok, false);

  const ok = await auth.signIn({ uid: 'mock_uid_an' });
  assert.equal(ok.ok, true);
  assert.equal(auth.getCurrentUser().uid, 'mock_uid_an');

  await auth.signOut();
  assert.equal(auth.getCurrentUser(), null);
});

test('documentService: lists only READY docs for ownerUid and enforces PERMISSION_DENIED for OTHER_UID', () => {
  const docs = createDocumentService({ useMock: true, storage: memoryStorage() });

  const csc13009 = docs.listReadyDocuments({ uid: 'mock_uid_an', courseId: 'course_csc13009' });
  assert.equal(csc13009.ok, true);
  assert.equal(csc13009.items.length, 5);
  assert.ok(csc13009.items.every((d) => d.status === DOCUMENT_STATUS.READY));
  assert.ok(csc13009.items.every((d) => d.ownerUid === 'mock_uid_an'));

  // Empty READY list for course_csc10008 (contains only FAILED seed)
  const csc10008 = docs.listReadyDocuments({ uid: 'mock_uid_an', courseId: 'course_csc10008' });
  assert.equal(csc10008.ok, true);
  assert.equal(csc10008.items.length, 0);

  // Access or delete OTHER_UID doc must return PERMISSION_DENIED
  const readOther = docs.getDocument({ uid: 'mock_uid_an', documentId: 'doc_csc13009_other' });
  assert.equal(readOther.ok, false);
  assert.equal(readOther.code, ERROR_CODES.PERMISSION_DENIED);

  const deleteOther = docs.deleteDocument({ uid: 'mock_uid_an', documentId: 'doc_csc13009_other' });
  assert.equal(deleteOther.ok, false);
  assert.equal(deleteOther.code, ERROR_CODES.PERMISSION_DENIED);
});

test('uploaderService: happy path PENDING -> Progress -> READY', async () => {
  const docs = createDocumentService({ useMock: true, storage: memoryStorage() });
  const uploader = createUploaderService({
    useMock: true,
    documentService: docs,
    behavior: { failUpload: false, failMetadataAfterUpload: false, stepDelayMs: 5 },
  });

  const { documentId, promise } = uploader.enqueue({
    uid: 'mock_uid_an',
    courseId: 'course_csc10008',
    fileName: 'Lecture_01.pdf',
    mimeType: 'application/pdf',
    sizeBytes: 4096,
    headBytes: PDF_MAGIC,
  });

  await promise;

  const task = uploader.getTasks()[0];
  assert.equal(task.state, UPLOAD_TASK_STATE.SUCCESS);
  assert.equal(task.progress, 100);

  const list = docs.listReadyDocuments({ uid: 'mock_uid_an', courseId: 'course_csc10008' });
  assert.equal(list.items.length, 1);
  assert.equal(list.items[0].documentId, documentId);
  assert.equal(list.items[0].status, DOCUMENT_STATUS.READY);
  assert.equal(list.items[0].schemaVersion, 1);
});

test('uploaderService: failUpload -> FAILED -> retry keeps SAME documentId -> READY', async () => {
  const docs = createDocumentService({ useMock: true, storage: memoryStorage() });
  const behavior = { failUpload: true, failMetadataAfterUpload: false, stepDelayMs: 5 };
  const uploader = createUploaderService({
    useMock: true,
    documentService: docs,
    behavior,
  });

  const { taskId, documentId, promise } = uploader.enqueue({
    uid: 'mock_uid_an',
    courseId: 'course_csc10008',
    fileName: 'Notes.txt',
    mimeType: 'text/plain',
    sizeBytes: 256,
    headBytes: TEXT_BYTES,
  });

  await promise;

  const failedTask = uploader.getTasks().find((t) => t.taskId === taskId);
  assert.equal(failedTask.state, UPLOAD_TASK_STATE.FAILED);
  assert.equal(failedTask.canRetry, true);
  assert.equal(
    docs.listReadyDocuments({ uid: 'mock_uid_an', courseId: 'course_csc10008' }).items.length,
    0,
  );

  // Retry with failure turned off: MUST keep the exact same documentId (idempotent)
  behavior.failUpload = false;
  await uploader.retry(taskId);

  const retriedTask = uploader.getTasks().find((t) => t.taskId === taskId);
  assert.equal(retriedTask.state, UPLOAD_TASK_STATE.SUCCESS);
  assert.equal(retriedTask.documentId, documentId);

  const list = docs.listReadyDocuments({ uid: 'mock_uid_an', courseId: 'course_csc10008' });
  assert.equal(list.items.length, 1);
  assert.equal(list.items[0].documentId, documentId);
  assert.equal(list.items[0].version, 2);
});

test('uploaderService: failMetadataAfterUpload -> FAILED -> retry keeps SAME documentId -> READY', async () => {
  const docs = createDocumentService({ useMock: true, storage: memoryStorage() });
  const behavior = { failUpload: false, failMetadataAfterUpload: true, stepDelayMs: 5 };
  const uploader = createUploaderService({
    useMock: true,
    documentService: docs,
    behavior,
  });

  const { taskId, documentId, promise } = uploader.enqueue({
    uid: 'mock_uid_an',
    courseId: 'course_csc10008',
    fileName: 'Slides.pdf',
    mimeType: 'application/pdf',
    sizeBytes: 1024,
    headBytes: PDF_MAGIC,
  });

  await promise;
  assert.equal(uploader.getTasks()[0].state, UPLOAD_TASK_STATE.FAILED);

  behavior.failMetadataAfterUpload = false;
  await uploader.retry(taskId);

  assert.equal(uploader.getTasks()[0].state, UPLOAD_TASK_STATE.SUCCESS);
  const ready = docs.listReadyDocuments({ uid: 'mock_uid_an', courseId: 'course_csc10008' }).items;
  assert.equal(ready.length, 1);
  assert.equal(ready[0].documentId, documentId);
});

test('uploaderService: cancel mid-upload removes PENDING metadata cleanly', async () => {
  const docs = createDocumentService({ useMock: true, storage: memoryStorage() });
  const uploader = createUploaderService({
    useMock: true,
    documentService: docs,
    behavior: { failUpload: false, failMetadataAfterUpload: false, stepDelayMs: 30 },
  });

  const { taskId, documentId, promise } = uploader.enqueue({
    uid: 'mock_uid_an',
    courseId: 'course_csc10008',
    fileName: 'CancelMe.txt',
    mimeType: 'text/plain',
    sizeBytes: 128,
    headBytes: TEXT_BYTES,
  });

  // Cancel right after starting
  await new Promise((r) => setTimeout(r, 15));
  const cancelled = uploader.cancel(taskId);
  assert.equal(cancelled, true);

  await promise;

  assert.equal(uploader.getTasks()[0].state, UPLOAD_TASK_STATE.CANCELLED);
  const found = docs._allRecordsUnsafe().find((d) => d.documentId === documentId);
  assert.equal(found, undefined);
});
