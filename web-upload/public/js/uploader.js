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
    return `doc_web_${crypto.randomUUID().replace(/-/g, '')}`;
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
  fileApi,
  behavior = { ...DEFAULT_MOCK_BEHAVIOR },
} = {}) {
  const tasks = new Map();
  const abortFlags = new Map();
  const requests = new Map();
  const listeners = new Set();
  let activeSession = null;

  function isCurrentSession(session) {
    return Boolean(session) && session === activeSession;
  }

  function getTasks() {
    return Array.from(tasks.values(), ({ _payload, ...task }) => task);
  }

  function emit() {
    const session = activeSession;
    const snapshot = getTasks();
    for (const cb of listeners) {
      if (activeSession !== session) break;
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
    const { session, courseId, fileName, mimeType, sizeBytes, headBytes } = payload;
    if (!isCurrentSession(session)) return;
    const { uid } = session;
    const task = tasks.get(taskId);
    if (!task) return;

    abortFlags.set(taskId, false);
    updateTask(taskId, {
      state: UPLOAD_TASK_STATE.VALIDATING,
      progress: 0,
      errorCode: null,
      errorMessage: null,
    });

    function stopIfInactive() {
      if (!isCurrentSession(session) || !tasks.has(taskId)) return true;
      if (!abortFlags.get(taskId)) return false;
      if (!fileApi) documentService.discardPending({ uid, documentId: task.documentId });
      updateTask(taskId, {
        state: UPLOAD_TASK_STATE.CANCELLED,
        errorCode: null,
        errorMessage: 'Đã hủy tải lên.',
        canRetry: false,
      });
      return true;
    }

    if (stopIfInactive()) return;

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

    if (fileApi) {
      const controller = new AbortController();
      requests.set(taskId, controller);
      updateTask(taskId, { state: UPLOAD_TASK_STATE.UPLOADING, progress: 5, canRetry: false });
      try {
        await fileApi.upload({
          uid, documentId: task.documentId, courseId, file: payload.file, fileName: fileName.trim(),
          mimeType: validation.normalizedMime, sizeBytes, attempt: payload.attempt,
          signal: AbortSignal.any([controller.signal, AbortSignal.timeout(60000)]),
          progress: (progress) => { if (isCurrentSession(session)) updateTask(taskId, { progress }); },
        });
        if (!stopIfInactive()) updateTask(taskId, {
          state: UPLOAD_TASK_STATE.SUCCESS, progress: 100, canRetry: false,
        });
      } catch (error) {
        if (!stopIfInactive()) updateTask(taskId, {
          state: UPLOAD_TASK_STATE.FAILED, errorCode: error.code ?? ERROR_CODES.UNAVAILABLE,
          errorMessage: error.message || 'Không thể tải tệp lên.', canRetry: error.retryable !== false,
        });
      } finally {
        requests.delete(taskId);
      }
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

      if (stopIfInactive()) return;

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

    if (stopIfInactive()) return;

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
      listener(getTasks());
      return () => listeners.delete(listener);
    },

    getTasks,
    isCurrentSession,

    setAccount(uid) {
      const previous = activeSession;
      const previousTasks = [...tasks.values()];
      activeSession = (useMock || fileApi) && uid ? Object.freeze({ uid }) : null;
      for (const request of requests.values()) request.abort();
      requests.clear();
      tasks.clear();
      abortFlags.clear();
      for (const task of previousTasks) {
        if (!fileApi && task.state !== UPLOAD_TASK_STATE.SUCCESS && task.state !== UPLOAD_TASK_STATE.CANCELLED) {
          documentService.discardPending({ uid: previous.uid, documentId: task.documentId });
        }
      }
      emit();
      return activeSession;
    },

    /**
     * Bắt đầu tải 1 tệp. Trả về { taskId, documentId, promise }.
     */
    enqueue({ session, courseId, fileName, mimeType, sizeBytes, headBytes = null, file = null }) {
      if (!isCurrentSession(session)) return null;
      const documentId = generateDocumentId();
      const taskId = `task_${documentId}`;
      const payload = { session, courseId, fileName, mimeType, sizeBytes, headBytes, file, attempt: {} };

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
      const promise = runUploadPipeline(taskId, payload);
      return { taskId, documentId, promise };
    },

    async enqueueFile(file, { session, courseId, isCurrentCourse }) {
      if (!isCurrentSession(session) || !isCurrentCourse()) return null;
      const headBytes = await readHeadBytes(file);
      if (!isCurrentSession(session) || !isCurrentCourse()) return null;
      return this.enqueue({
        session,
        courseId,
        fileName: file.name,
        mimeType: file.type,
        sizeBytes: file.size,
        headBytes,
        file,
      });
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
      requests.get(taskId)?.abort();
      return true;
    },

    /**
     * Thử lại task bị FAILED với CÙNG documentId (idempotent).
     */
    retry(taskId) {
      const task = tasks.get(taskId);
      if (!task || !isCurrentSession(task._payload.session) ||
          task.state !== UPLOAD_TASK_STATE.FAILED || !task.canRetry) {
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
          abortFlags.delete(id);
        }
      }
      emit();
    },

    dismissTask(taskId) {
      const task = tasks.get(taskId);
      if (task?.state !== UPLOAD_TASK_STATE.FAILED) return;
      if (!fileApi) documentService.discardPending({ uid: task._payload.session.uid, documentId: task.documentId });
      tasks.delete(taskId);
      abortFlags.delete(taskId);
      emit();
    },
  };
}
