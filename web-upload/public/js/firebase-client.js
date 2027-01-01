import { FIREBASE_CONFIG } from "./firebase-config.js";

const loopback = 'http://127.0.0.1:';
const emulator = new URLSearchParams(globalThis.location?.search).get('mode') === 'firebase-emulator' &&
  ['127.0.0.1', 'localhost'].includes(globalThis.location?.hostname);

export const FIREBASE_SETTINGS = emulator ? {
  projectId: 'demo-uniflow', apiKey: 'demo-local-only',
  authOrigin: loopback + '9099/identitytoolkit.googleapis.com',
  tokenOrigin: loopback + '9099/securetoken.googleapis.com',
  firestoreOrigin: loopback + '8080',
  endpoint: globalThis.location.origin,
} : FIREBASE_CONFIG.endpoint ? FIREBASE_CONFIG : null;

export function createFirebaseAuth(settings, fetchImpl = fetch) {
  let session = null;
  let generation = 0;
  const listeners = new Set();
  const notify = () => listeners.forEach((listener) => listener(session?.user ?? null));

  async function authRequest(origin, route, body, contentType) {
    const response = await fetchImpl((origin ?? 'https://' + route.host) + route.path +
      '?key=' + encodeURIComponent(settings.apiKey), {
      method: 'POST', headers: { 'Content-Type': contentType }, body, redirect: 'error',
      signal: AbortSignal.timeout(15000),
    });
    if (!response.ok) throw new Error('Yêu cầu Firebase Auth thất bại.');
    return response.json();
  }

  return {
    getCurrentUser: () => session?.user ?? null,
    onAuthStateChanged(listener) {
      listeners.add(listener);
      listener(session?.user ?? null);
      return () => listeners.delete(listener);
    },
    async signIn({ email, password }) {
      const request = ++generation;
      try {
        const result = await authRequest(settings.authOrigin, {
          host: 'identitytoolkit.googleapis.com', path: '/v1/accounts:signInWithPassword',
        }, JSON.stringify({ email: email.trim(), password, returnSecureToken: true }), 'application/json');
        if (request !== generation) return { ok: false, message: 'Phiên đăng nhập đã thay đổi.' };
        const user = Object.freeze({ uid: result.localId, email: result.email });
        session = { user, idToken: result.idToken, refreshToken: result.refreshToken,
          expires: Date.now() + Number(result.expiresIn) * 1000 };
        notify();
        return { ok: true, user };
      } catch {
        return { ok: false, message: 'Không thể đăng nhập Firebase. Hãy kiểm tra email, mật khẩu và kết nối.' };
      }
    },
    async signOut() {
      generation++;
      session = null;
      notify();
    },
    async token(uid, forceRefresh = false) {
      const current = session;
      if (current?.user.uid !== uid) throw new Error('Phiên đăng nhập đã thay đổi.');
      if (!forceRefresh && Date.now() + 60000 < current.expires) return current.idToken;
      const result = await authRequest(settings.tokenOrigin, {
        host: 'securetoken.googleapis.com', path: '/v1/token',
      }, new URLSearchParams({ grant_type: 'refresh_token', refresh_token: current.refreshToken }),
      'application/x-www-form-urlencoded');
      if (current !== session || result.user_id !== uid) throw new Error('Phiên đăng nhập đã thay đổi.');
      current.idToken = result.id_token;
      current.refreshToken = result.refresh_token;
      current.expires = Date.now() + Number(result.expires_in) * 1000;
      return current.idToken;
    },
  };
}

export function createFirestoreDocuments({ settings, auth, fileApi, fetchImpl = fetch }) {
  const db = (settings.firestoreOrigin ?? 'https://firestore.googleapis.com') + '/v1/projects/' +
    encodeURIComponent(settings.projectId) + '/databases/(default)/documents/users/';
  const listeners = new Set();

  async function list(uid, collection) {
    const token = await auth.token(uid);
    const found = [];
    let pageToken;
    do {
      const url = new URL(db + encodeURIComponent(uid) + '/' + collection);
      url.searchParams.set('pageSize', '100');
      if (pageToken) url.searchParams.set('pageToken', pageToken);
      const response = await fetchImpl(url, { headers: { Authorization: 'Bearer ' + token },
        redirect: 'error', signal: AbortSignal.timeout(15000) });
      if (auth.getCurrentUser()?.uid !== uid || !response.ok) throw new Error('Không thể đọc dữ liệu Firestore.');
      const result = await response.json();
      found.push(...(result.documents ?? []));
      pageToken = result.nextPageToken;
    } while (pageToken);
    return found;
  }

  const id = (record) => record.name.split('/').at(-1);
  const string = (record, name) => record.fields?.[name]?.stringValue;
  const number = (record, name) => Number(record.fields?.[name]?.integerValue ?? 0);

  return {
    subscribe(listener) {
      listeners.add(listener);
      return () => listeners.delete(listener);
    },
    async listCourses(uid) {
      return (await list(uid, 'courses')).flatMap((record) => {
        const title = string(record, 'courseName');
        return title ? [{ courseId: id(record), title, code: string(record, 'courseCode') ?? id(record) }] : [];
      });
    },
    async listReadyDocuments({ uid, courseId }) {
      if (!courseId) return { ok: true, items: [] };
      try {
        const items = (await list(uid, 'documents'))
          .filter((r) => string(r, 'courseId') === courseId && string(r, 'ownerUid') === uid &&
            string(r, 'status') === 'READY' && string(r, 'provider') === 'SUPABASE')
          .map((r) => ({ documentId: id(r), fileName: string(r, 'fileName'), mimeType: string(r, 'mimeType'),
            sizeBytes: number(r, 'sizeBytes'), version: number(r, 'version'),
            createdAt: r.fields?.createdAt?.timestampValue }))
          .sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt)));
        return { ok: true, items };
      } catch (error) {
        return { ok: false, message: error.message };
      }
    },
    async deleteDocument(args) {
      try {
        await fileApi.deleteDocument(args);
        if (auth.getCurrentUser()?.uid === args.uid) listeners.forEach((listener) => listener());
        return { ok: true };
      } catch (error) {
        return { ok: false, message: error.message };
      }
    },
  };
}
