import { DEFAULT_MOCK_BEHAVIOR, ERROR_CODES, USE_MOCK } from './config.js';
import { validateUploadFile } from './validator.js';

export const UPLOAD_TASK_STATE = Object.freeze({
  VALIDATING: 'VALIDATING',
  UPLOADING: 'UPLOADING',
  SUCCESS: 'SUCCESS',
  FAILED: 'FAILED',
  CANCELLED: 'CANCELLED',
});

const PROGRESS_STEPS = [15, 38, 64, 88, 100];

function generateDocumentId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return `doc_web_${crypto.randomUUID().replace(/-/g, '').slice(0, 12)}`;
  }
  return `doc_web_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
}

function delay(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

/**
 * Đọc tối đa 16 byte đầu của File/Blob trình duyệt để kiểm tra magic bytes.
 */
export async function readHeadBytes(file) {
  if (!file || typeof file.slice !== 'function') {
    return null;
  }
  const slice = file.slice(0, 16);
  if (typeof slice.arrayBuffer === 'function') {
    const buffer = await slice.arrayBuffer();
    return new Uint8Array(buffer);
  }
  return null;
}

/**
 * Lớp trừu tượng tải tệp (mock tương đương uploadBytesResumable của Firebase Storage).
 * Luồng: Validate → PENDING → Progress theo nấc → xác minh → READY.
 * Hỗ trợ: cancel() và retry(taskId) dùng CÙNG documentId (idempotent).
 */
export function createUploaderService({
  useMock = USE_MOCK,
  documentService,
  behavior = { ...DEFAULT_MOCK_BEHAVIOR },
} = {}) {
  const tasks = new Map();
  const abortFlags = new Map();
  const listeners = new Set();

  function emit() {
    const snapshot = Array.from(tasks.values()).map((t) => ({ ...t }));
    for (const cb of listeners) {
      cb(snapshot);
    }
  }

  function updateTask(taskId, patch) {
    const current = tasks.get(taskId);
    if (!current) return null;
    const next = { ...current, ...patch };
    tasks.set(taskId, next);
    emit();
    return next;
  }

  async function runUploadPipeline(taskId, payload) {
    const { uid, courseId, fileName, mimeType, sizeBytes, headBytes } = payload;
    const task = tasks.get(taskId);
    if (!task) return;

    abortFlags.set(taskId, false);
    updateTask(taskId, {
      state: UPLOAD_TASK_STATE.VALIDATING,
      progress: 0,
      errorCode: null,
      errorMessage: null,
    });

    if (!useMock) {
      updateTask(taskId, {
        state: UPLOAD_TASK_STATE.FAILED,
        errorCode: ERROR_CODES.UNAVAILABLE,
        errorMessage: 'Firebase Storage chưa được kích hoạt.',
      });
      return;
    }

    const validation = validateUploadFile({
      fileName,
      mimeType,
      sizeBytes,
      headBytes,
    });

    if (!validation.ok) {
      updateTask(taskId, {
        state: UPLOAD_TASK_STATE.FAILED,
        errorCode: validation.code,
        errorMessage: validation.message,
        canRetry: false,
      });
      return;
    }

    const pendingRes = documentService.upsertPending({
      uid,
      documentId: task.documentId,
      courseId,
      fileName: fileName.trim(),
      mimeType: validation.normalizedMime,
      sizeBytes,
    });

    if (!pendingRes.ok) {
      updateTask(taskId, {
        state: UPLOAD_TASK_STATE.FAILED,
        errorCode: pendingRes.code,
        errorMessage: pendingRes.message,
        canRetry: pendingRes.code !== ERROR_CODES.PERMISSION_DENIED,
      });
      return;
    }

    updateTask(taskId, {
      state: UPLOAD_TASK_STATE.UPLOADING,
      progress: 5,
      canRetry: true,
    });

    const stepDelay = Math.max(0, Number(behavior.stepDelayMs ?? DEFAULT_MOCK_BEHAVIOR.stepDelayMs));

    for (let i = 0; i < PROGRESS_STEPS.length; i += 1) {
      if (stepDelay > 0) {
        await delay(stepDelay);
      }

      if (abortFlags.get(taskId)) {
        documentService.discardPending({ uid, documentId: task.documentId });
        updateTask(taskId, {
          state: UPLOAD_TASK_STATE.CANCELLED,
          errorCode: null,
          errorMessage: 'Đã hủy tải lên.',
          canRetry: false,
        });
        return;
      }

      const pct = PROGRESS_STEPS[i];

      // Mô phỏng lỗi mạng giữa chừng
      if (behavior.failUpload && i === 2) {
        documentService.markFailed({ uid, documentId: task.documentId });
        updateTask(taskId, {
          state: UPLOAD_TASK_STATE.FAILED,
          progress: pct,
          errorCode: ERROR_CODES.UNAVAILABLE,
          errorMessage: 'Mất kết nối trong lúc tải lên (mô phỏng). Bấm "Thử lại" để tiếp tục với cùng documentId.',
          canRetry: true,
        });
        return;
      }

      updateTask(taskId, { progress: pct });
    }

    // Mô phỏng upload bytes xong 100% nhưng ghi metadata READY bị lỗi → retry dùng CÙNG documentId
    if (behavior.failMetadataAfterUpload) {
      documentService.markFailed({ uid, documentId: task.documentId });
      updateTask(taskId, {
        state: UPLOAD_TASK_STATE.FAILED,
        progress: 100,
        errorCode: ERROR_CODES.UNAVAILABLE,
        errorMessage: 'Tải bytes xong nhưng ghi metadata thất bại (mô phỏng). Bấm "Thử lại" để đồng bộ lại với cùng documentId.',
        canRetry: true,
      });
      return;
    }

    const readyRes = documentService.markReady({ uid, documentId: task.documentId });
    if (!readyRes.ok) {
      updateTask(taskId, {
        state: UPLOAD_TASK_STATE.FAILED,
        errorCode: readyRes.code,
        errorMessage: readyRes.message,
        canRetry: true,
      });
      return;
    }

    updateTask(taskId, {
      state: UPLOAD_TASK_STATE.SUCCESS,
      progress: 100,
      errorCode: null,
      errorMessage: null,
      canRetry: false,
    });
  }

  return {
    behavior,

    subscribe(listener) {
      listeners.add(listener);
      listener(Array.from(tasks.values()).map((t) => ({ ...t })));
      return () => listeners.delete(listener);
    },

    getTasks() {
      return Array.from(tasks.values()).map((t) => ({ ...t }));
    },

    /**
     * Bắt đầu tải 1 tệp. Trả về { taskId, documentId, promise }.
     */
    enqueue({ uid, courseId, fileName, mimeType, sizeBytes, headBytes = null }) {
      const documentId = generateDocumentId();
      const taskId = `task_${documentId}`;
      const payload = { uid, courseId, fileName, mimeType, sizeBytes, headBytes };

      tasks.set(taskId, {
        taskId,
        documentId,
        courseId,
        fileName: (fileName || '').trim() || '(Không tên)',
        sizeBytes: Number(sizeBytes) || 0,
        state: UPLOAD_TASK_STATE.VALIDATING,
        progress: 0,
        errorCode: null,
        errorMessage: null,
        canRetry: false,
        _payload: payload,
      });
      emit();

      const promise = runUploadPipeline(taskId, payload);
      return { taskId, documentId, promise };
    },

    /**
     * Hủy task đang tải và dọn metadata PENDING.
     */
    cancel(taskId) {
      const task = tasks.get(taskId);
      if (!task) return false;
      if (task.state !== UPLOAD_TASK_STATE.UPLOADING && task.state !== UPLOAD_TASK_STATE.VALIDATING) {
        return false;
      }
      abortFlags.set(taskId, true);
      return true;
    },

    /**
     * Thử lại task bị FAILED với CÙNG documentId (idempotent).
     */
    retry(taskId) {
      const task = tasks.get(taskId);
      if (!task || task.state !== UPLOAD_TASK_STATE.FAILED || !task.canRetry) {
        return null;
      }
      return runUploadPipeline(taskId, task._payload);
    },

    clearFinished() {
      for (const [id, task] of tasks.entries()) {
        if (
          task.state === UPLOAD_TASK_STATE.SUCCESS ||
          task.state === UPLOAD_TASK_STATE.CANCELLED
        ) {
          tasks.delete(id);
        }
      }
      emit();
    },

    dismissTask(taskId) {
      tasks.delete(taskId);
      emit();
    },
  };
}
