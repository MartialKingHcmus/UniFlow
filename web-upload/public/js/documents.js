import { DOCUMENT_STATUS, ERROR_CODES, USE_MOCK } from './config.js';
import { buildStoragePath } from './validator.js';

const STORAGE_KEY = 'uniflow_web_upload_mock_docs_v1';

/**
 * Danh sách học kỳ & môn học khớp với MockSeed.kt trên Android (courseId ổn định).
 * TODO(TV4): Khi bật Firebase, đọc trực tiếp từ collection `courses` của TV4.
 */
export const MOCK_SEMESTERS = Object.freeze([
  { semesterId: 'sem_2025_2026_1', name: 'HK1 2025-2026' },
  { semesterId: 'sem_2025_2026_2', name: 'HK2 2025-2026' },
]);

export const MOCK_COURSES = Object.freeze([
  {
    courseId: 'course_csc13009',
    semesterId: 'sem_2025_2026_1',
    code: 'CSC13009',
    title: 'Phát triển ứng dụng di động',
  },
  {
    courseId: 'course_csc13002',
    semesterId: 'sem_2025_2026_1',
    code: 'CSC13002',
    title: 'Nhập môn công nghệ phần mềm',
  },
  {
    courseId: 'course_csc14003',
    semesterId: 'sem_2025_2026_1',
    code: 'CSC14003',
    title: 'Cơ sở trí tuệ nhân tạo',
  },
  {
    courseId: 'course_csc10008',
    semesterId: 'sem_2025_2026_1',
    code: 'CSC10008',
    title: 'Mạng máy tính',
  },
]);

function createSeedDocuments() {
  return [
    // course_csc13009 — 5 READY cho mock_uid_an (khớp Android 2.2) + 3 non-READY + 1 OTHER_UID
    {
      documentId: 'doc_csc13009_01',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc13009',
      projectId: null,
      fileName: 'Bai_tap_Thuc_hanh_Tuan04.pdf',
      storagePath: 'users/mock_uid_an/documents/doc_csc13009_01/original.pdf',
      mimeType: 'application/pdf',
      sizeBytes: 3984588,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.READY,
      version: 1,
      createdAt: '2025-12-02T09:15:00.000Z',
      updatedAt: '2025-12-02T09:15:00.000Z',
      schemaVersion: 1,
    },
    {
      documentId: 'doc_csc13009_02',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc13009',
      projectId: null,
      fileName: 'De_cuong_Do_an_Nhom08.docx',
      storagePath: 'users/mock_uid_an/documents/doc_csc13009_02/original.docx',
      mimeType: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
      sizeBytes: 1153433,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.READY,
      version: 1,
      createdAt: '2025-11-30T14:20:00.000Z',
      updatedAt: '2025-11-30T14:20:00.000Z',
      schemaVersion: 1,
    },
    {
      documentId: 'doc_csc13009_03',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc13009',
      projectId: null,
      fileName: 'Ghi_chu_StateFlow_Coroutines.txt',
      storagePath: 'users/mock_uid_an/documents/doc_csc13009_03/original.txt',
      mimeType: 'text/plain',
      sizeBytes: 18432,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.READY,
      version: 1,
      createdAt: '2025-11-29T18:05:00.000Z',
      updatedAt: '2025-11-29T18:05:00.000Z',
      schemaVersion: 1,
    },
    {
      documentId: 'doc_csc13009_04',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc13009',
      projectId: null,
      fileName: 'So_do_Navigation_Flow.png',
      storagePath: 'users/mock_uid_an/documents/doc_csc13009_04/original.png',
      mimeType: 'image/png',
      sizeBytes: 640512,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.READY,
      version: 1,
      createdAt: '2025-11-27T11:30:00.000Z',
      updatedAt: '2025-11-27T11:30:00.000Z',
      schemaVersion: 1,
    },
    {
      documentId: 'doc_csc13009_05',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc13009',
      projectId: null,
      fileName: 'Chuong_01_Jetpack_Compose.pdf',
      storagePath: 'users/mock_uid_an/documents/doc_csc13009_05/original.pdf',
      mimeType: 'application/pdf',
      sizeBytes: 2411724,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.READY,
      version: 1,
      createdAt: '2025-11-25T08:00:00.000Z',
      updatedAt: '2025-11-25T08:00:00.000Z',
      schemaVersion: 1,
    },
    // Các bản ghi không READY & khác UID: PHẢI bị ẩn khỏi danh sách chính của mock_uid_an
    {
      documentId: 'doc_csc13009_pending',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc13009',
      projectId: null,
      fileName: 'Dang_tai_do.pdf',
      storagePath: 'users/mock_uid_an/documents/doc_csc13009_pending/original.pdf',
      mimeType: 'application/pdf',
      sizeBytes: 512000,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.PENDING,
      version: 1,
      createdAt: '2025-12-03T08:00:00.000Z',
      updatedAt: '2025-12-03T08:00:00.000Z',
      schemaVersion: 1,
    },
    {
      documentId: 'doc_csc13009_failed',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc13009',
      projectId: null,
      fileName: 'Tai_len_loi.pdf',
      storagePath: 'users/mock_uid_an/documents/doc_csc13009_failed/original.pdf',
      mimeType: 'application/pdf',
      sizeBytes: 102400,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.FAILED,
      version: 1,
      createdAt: '2025-12-03T07:00:00.000Z',
      updatedAt: '2025-12-03T07:00:00.000Z',
      schemaVersion: 1,
    },
    {
      documentId: 'doc_csc13009_other',
      ownerUid: 'mock_uid_other',
      courseId: 'course_csc13009',
      projectId: null,
      fileName: 'Tai_lieu_rieng_nguoi_khac.pdf',
      storagePath: 'users/mock_uid_other/documents/doc_csc13009_other/original.pdf',
      mimeType: 'application/pdf',
      sizeBytes: 245760,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.READY,
      version: 1,
      createdAt: '2025-12-01T10:00:00.000Z',
      updatedAt: '2025-12-01T10:00:00.000Z',
      schemaVersion: 1,
    },
    // course_csc13002 — 2 READY
    {
      documentId: 'doc_csc13002_01',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc13002',
      projectId: null,
      fileName: 'Slide_03_UseCase_Diagram.pdf',
      storagePath: 'users/mock_uid_an/documents/doc_csc13002_01/original.pdf',
      mimeType: 'application/pdf',
      sizeBytes: 1850000,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.READY,
      version: 1,
      createdAt: '2025-11-28T09:00:00.000Z',
      updatedAt: '2025-11-28T09:00:00.000Z',
      schemaVersion: 1,
    },
    {
      documentId: 'doc_csc13002_02',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc13002',
      projectId: null,
      fileName: 'Checklist_Code_Review.txt',
      storagePath: 'users/mock_uid_an/documents/doc_csc13002_02/original.txt',
      mimeType: 'text/plain',
      sizeBytes: 6420,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.READY,
      version: 1,
      createdAt: '2025-11-22T15:40:00.000Z',
      updatedAt: '2025-11-22T15:40:00.000Z',
      schemaVersion: 1,
    },
    // course_csc14003 — 1 READY
    {
      documentId: 'doc_csc14003_01',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc14003',
      projectId: null,
      fileName: 'A_Star_Heuristic_Search.pdf',
      storagePath: 'users/mock_uid_an/documents/doc_csc14003_01/original.pdf',
      mimeType: 'application/pdf',
      sizeBytes: 3120000,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.READY,
      version: 1,
      createdAt: '2025-11-20T10:10:00.000Z',
      updatedAt: '2025-11-20T10:10:00.000Z',
      schemaVersion: 1,
    },
    // course_csc10008 — 0 READY (chỉ có 1 bản ghi FAILED để thấy trạng thái rỗng)
    {
      documentId: 'doc_csc10008_failed',
      ownerUid: 'mock_uid_an',
      courseId: 'course_csc10008',
      projectId: null,
      fileName: 'TCP_UDP_Draft.pdf',
      storagePath: 'users/mock_uid_an/documents/doc_csc10008_failed/original.pdf',
      mimeType: 'application/pdf',
      sizeBytes: 98000,
      visibility: 'PRIVATE',
      status: DOCUMENT_STATUS.FAILED,
      version: 1,
      createdAt: '2025-11-18T12:00:00.000Z',
      updatedAt: '2025-11-18T12:00:00.000Z',
      schemaVersion: 1,
    },
  ];
}

function createMemoryStorage() {
  const map = new Map();
  return {
    getItem: (k) => (map.has(k) ? map.get(k) : null),
    setItem: (k, v) => map.set(k, String(v)),
    removeItem: (k) => map.delete(k),
  };
}

function getDefaultStorage() {
  try {
    if (typeof globalThis !== 'undefined' && globalThis.localStorage) {
      return globalThis.localStorage;
    }
  } catch {
    // Fallback to in-memory storage in Node tests.
  }
  return createMemoryStorage();
}

/**
 * Lớp trừu tượng quản lý danh sách môn học & metadata tài liệu cho Web Upload.
 * Giữ đúng schema Agent.md mục 5.1 và phân quyền theo UID (Agent.md 1A.2).
 */
export function createDocumentService({
  useMock = USE_MOCK,
  storage = getDefaultStorage(),
} = {}) {
  let documents = loadDocuments(storage);
  const listeners = new Set();

  function persist() {
    storage.setItem(STORAGE_KEY, JSON.stringify(documents));
  }

  function notify() {
    for (const cb of listeners) {
      cb();
    }
  }

  function ensureMock() {
    if (!useMock) {
      return {
        ok: false,
        code: ERROR_CODES.UNAVAILABLE,
        message: 'Firestore chưa được kích hoạt. Đặt USE_MOCK = true để dùng chế độ minh họa.',
      };
    }
    return null;
  }

  return {
    subscribe(listener) {
      listeners.add(listener);
      return () => listeners.delete(listener);
    },

    listCourses() {
      return MOCK_COURSES.map((c) => ({ ...c }));
    },

    listReadyDocuments({ uid, courseId }) {
      const blocked = ensureMock();
      if (blocked) return blocked;
      if (!uid) {
        return {
          ok: false,
          code: ERROR_CODES.UNAUTHENTICATED,
          message: 'Bạn cần đăng nhập để xem tài liệu.',
        };
      }
      if (!courseId) {
        return {
          ok: false,
          code: ERROR_CODES.INVALID_ARGUMENT,
          message: 'Chưa chọn môn học.',
        };
      }

      const items = documents
        .filter(
          (doc) =>
            doc.ownerUid === uid &&
            doc.courseId === courseId &&
            doc.status === DOCUMENT_STATUS.READY,
        )
        .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
        .map((doc) => ({ ...doc }));

      return { ok: true, items };
    },

    getDocument({ uid, documentId }) {
      const blocked = ensureMock();
      if (blocked) return blocked;
      if (!uid) {
        return {
          ok: false,
          code: ERROR_CODES.UNAUTHENTICATED,
          message: 'Bạn cần đăng nhập.',
        };
      }
      const found = documents.find((d) => d.documentId === documentId);
      if (!found) {
        return {
          ok: false,
          code: ERROR_CODES.NOT_FOUND,
          message: 'Không tìm thấy tài liệu.',
        };
      }
      if (found.ownerUid !== uid) {
        return {
          ok: false,
          code: ERROR_CODES.PERMISSION_DENIED,
          message: 'Bạn không có quyền truy cập tài liệu này.',
        };
      }
      return { ok: true, item: { ...found } };
    },

    /**
     * Tạo hoặc cập nhật lại metadata PENDING (idempotent theo documentId để hỗ trợ retry).
     */
    upsertPending({ uid, documentId, courseId, fileName, mimeType, sizeBytes }) {
      const blocked = ensureMock();
      if (blocked) return blocked;
      if (!uid) {
        return {
          ok: false,
          code: ERROR_CODES.UNAUTHENTICATED,
          message: 'Bạn cần đăng nhập trước khi tải tài liệu lên.',
        };
      }

      const now = new Date().toISOString();
      const existingIndex = documents.findIndex((d) => d.documentId === documentId);
      if (existingIndex >= 0) {
        const existing = documents[existingIndex];
        if (existing.ownerUid !== uid) {
          return {
            ok: false,
            code: ERROR_CODES.PERMISSION_DENIED,
            message: 'Không có quyền cập nhật tài liệu này.',
          };
        }
        const updated = {
          ...existing,
          fileName,
          mimeType,
          sizeBytes,
          storagePath: buildStoragePath(uid, documentId, fileName),
          status: DOCUMENT_STATUS.PENDING,
          version: existing.version + 1,
          updatedAt: now,
        };
        documents[existingIndex] = updated;
        persist();
        notify();
        return { ok: true, item: { ...updated } };
      }

      const record = {
        documentId,
        ownerUid: uid,
        courseId,
        projectId: null,
        fileName,
        storagePath: buildStoragePath(uid, documentId, fileName),
        mimeType,
        sizeBytes,
        visibility: 'PRIVATE',
        status: DOCUMENT_STATUS.PENDING,
        version: 1,
        createdAt: now,
        updatedAt: now,
        schemaVersion: 1,
      };
      documents.push(record);
      persist();
      notify();
      return { ok: true, item: { ...record } };
    },

    markReady({ uid, documentId }) {
      const blocked = ensureMock();
      if (blocked) return blocked;
      const idx = documents.findIndex((d) => d.documentId === documentId);
      if (idx < 0) {
        return { ok: false, code: ERROR_CODES.NOT_FOUND, message: 'Không tìm thấy tài liệu.' };
      }
      if (documents[idx].ownerUid !== uid) {
        return { ok: false, code: ERROR_CODES.PERMISSION_DENIED, message: 'Không có quyền cập nhật.' };
      }
      documents[idx] = {
        ...documents[idx],
        status: DOCUMENT_STATUS.READY,
        updatedAt: new Date().toISOString(),
      };
      persist();
      notify();
      return { ok: true, item: { ...documents[idx] } };
    },

    markFailed({ uid, documentId }) {
      const blocked = ensureMock();
      if (blocked) return blocked;
      const idx = documents.findIndex((d) => d.documentId === documentId);
      if (idx < 0) {
        return { ok: false, code: ERROR_CODES.NOT_FOUND, message: 'Không tìm thấy tài liệu.' };
      }
      if (documents[idx].ownerUid !== uid) {
        return { ok: false, code: ERROR_CODES.PERMISSION_DENIED, message: 'Không có quyền cập nhật.' };
      }
      documents[idx] = {
        ...documents[idx],
        status: DOCUMENT_STATUS.FAILED,
        updatedAt: new Date().toISOString(),
      };
      persist();
      notify();
      return { ok: true, item: { ...documents[idx] } };
    },

    /**
     * Hủy upload PENDING (dọn metadata tạm).
     */
    discardPending({ uid, documentId }) {
      const blocked = ensureMock();
      if (blocked) return blocked;
      const idx = documents.findIndex((d) => d.documentId === documentId);
      if (idx < 0) return { ok: true };
      if (documents[idx].ownerUid !== uid) {
        return { ok: false, code: ERROR_CODES.PERMISSION_DENIED, message: 'Không có quyền hủy.' };
      }
      if (documents[idx].status === DOCUMENT_STATUS.READY) {
        return {
          ok: false,
          code: ERROR_CODES.INVALID_ARGUMENT,
          message: 'Tài liệu đã ở trạng thái READY.',
        };
      }
      documents.splice(idx, 1);
      persist();
      notify();
      return { ok: true };
    },

    /**
     * Xóa tài liệu theo máy trạng thái: DELETING → xóa bytes + metadata.
     */
    deleteDocument({ uid, documentId }) {
      const blocked = ensureMock();
      if (blocked) return blocked;
      if (!uid) {
        return { ok: false, code: ERROR_CODES.UNAUTHENTICATED, message: 'Bạn cần đăng nhập.' };
      }
      const idx = documents.findIndex((d) => d.documentId === documentId);
      if (idx < 0) {
        return { ok: false, code: ERROR_CODES.NOT_FOUND, message: 'Không tìm thấy tài liệu.' };
      }
      if (documents[idx].ownerUid !== uid) {
        return {
          ok: false,
          code: ERROR_CODES.PERMISSION_DENIED,
          message: 'Bạn chỉ có thể xóa tài liệu do chính mình tải lên.',
        };
      }
      // Chuyển DELETING trước rồi hoàn tất xóa trong bộ nhớ mock
      documents[idx] = {
        ...documents[idx],
        status: DOCUMENT_STATUS.DELETING,
        updatedAt: new Date().toISOString(),
      };
      documents.splice(idx, 1);
      persist();
      notify();
      return { ok: true };
    },

    /**
     * Chỉ dùng cho kiểm thử / nút "Khôi phục dữ liệu mẫu" ở chế độ mock.
     */
    resetDemoData() {
      documents = createSeedDocuments();
      persist();
      notify();
      return { ok: true };
    },

    /**
     * Inspect nội bộ (chỉ phục vụ unit test để xác minh PENDING/FAILED không lọt ra danh sách READY).
     */
    _allRecordsUnsafe() {
      return documents.map((d) => ({ ...d }));
    },
  };
}

function loadDocuments(storage) {
  try {
    const raw = storage.getItem(STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed)) {
        return parsed;
      }
    }
  } catch {
    // Fallback to clean seed if storage data is corrupted.
  }
  const seed = createSeedDocuments();
  storage.setItem(STORAGE_KEY, JSON.stringify(seed));
  return seed;
}
