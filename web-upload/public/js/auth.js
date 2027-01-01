import { ERROR_CODES, USE_MOCK } from './config.js';

export const MOCK_ACCOUNTS = Object.freeze([
  {
    uid: 'mock_uid_an',
    email: 'an.huynh@student.hcmus.edu.vn',
    displayName: 'Huỳnh Vĩnh An (MSSV 24120162)',
  },
  {
    uid: 'mock_uid_other',
    email: 'other.student@student.hcmus.edu.vn',
    displayName: 'Sinh viên khác (Kiểm thử phân quyền)',
  },
]);

const STORAGE_KEY = 'uniflow_web_upload_mock_session_v1';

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
    // Fallback to in-memory storage when localStorage is unavailable.
  }
  return createMemoryStorage();
}

/**
 * Lớp trừu tượng xác thực cho Web Upload.
 * Khi USE_MOCK = true: đăng nhập giả theo tài khoản demo (mock_uid_an / mock_uid_other).
 * Khi USE_MOCK = false: điểm nối cho Firebase Auth (chưa bật trong chế độ mock).
 */
export function createAuthService({
  useMock = USE_MOCK,
  storage = getDefaultStorage(),
} = {}) {
  let currentUser = useMock ? loadPersistedUser(storage) : null;
  const listeners = new Set();

  function notify() {
    for (const listener of listeners) {
      listener(currentUser);
    }
  }

  function persist(user) {
    if (user) {
      storage.setItem(STORAGE_KEY, JSON.stringify(user));
    } else {
      storage.removeItem(STORAGE_KEY);
    }
  }

  return {
    getCurrentUser() {
      return currentUser;
    },

    onAuthStateChanged(callback) {
      listeners.add(callback);
      callback(currentUser);
      return () => listeners.delete(callback);
    },

    async signIn({ email, password, uid }) {
      if (!useMock) {
        return {
          ok: false,
          code: ERROR_CODES.UNAVAILABLE,
          message: 'Firebase Auth chưa được kích hoạt. Đặt USE_MOCK = true để chạy chế độ minh họa.',
        };
      }

      if (uid) {
        const byUid = MOCK_ACCOUNTS.find((a) => a.uid === uid);
        if (!byUid) {
          return {
            ok: false,
            code: ERROR_CODES.INVALID_ARGUMENT,
            message: 'Tài khoản minh họa không tồn tại.',
          };
        }
        currentUser = { ...byUid };
        persist(currentUser);
        notify();
        return { ok: true, user: currentUser };
      }

      const normalizedEmail = (email || '').trim().toLowerCase();
      if (!normalizedEmail || !normalizedEmail.includes('@')) {
        return {
          ok: false,
          code: ERROR_CODES.INVALID_ARGUMENT,
          message: 'Vui lòng nhập email hợp lệ.',
        };
      }

      if (!password || password.length < 4) {
        return {
          ok: false,
          code: ERROR_CODES.INVALID_ARGUMENT,
          message: 'Mật khẩu tối thiểu 4 ký tự.',
        };
      }

      const matched = MOCK_ACCOUNTS.find((a) => a.email.toLowerCase() === normalizedEmail);
      if (!matched) {
        return {
          ok: false,
          code: ERROR_CODES.INVALID_ARGUMENT,
          message: 'Email này không thuộc tài khoản minh họa. Hãy chọn một tài khoản demo.',
        };
      }
      currentUser = { ...matched };

      persist(currentUser);
      notify();
      return { ok: true, user: currentUser };
    },

    async signOut() {
      currentUser = null;
      persist(null);
      notify();
      return { ok: true };
    },
  };
}

function loadPersistedUser(storage) {
  try {
    const raw = storage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    const account = MOCK_ACCOUNTS.find((candidate) =>
      candidate.uid === parsed?.uid && candidate.email === parsed?.email
    );
    if (account) return { ...account };
  } catch {
    // Ignore corrupted mock session data.
  }
  return null;
}
