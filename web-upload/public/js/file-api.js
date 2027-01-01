function apiError(code, message, retryable = false) {
  return Object.assign(new Error(message), { code, retryable });
}

export function createFileApi({ endpoint, getToken, fetchImpl = fetch }) {
  const base = new URL(endpoint);
  if (base.username || base.password || base.search || base.hash ||
      (base.protocol !== 'https:' && !(base.protocol === 'http:' && ['127.0.0.1', 'localhost'].includes(base.hostname)))) {
    throw new Error('File API URL không hợp lệ.');
  }
  const prefix = base.href.replace(/\/$/, '') + '/v1/files/';

  function signedUrl(value) {
    const url = new URL(value);
    if (url.origin !== base.origin || url.username || url.password ||
        !url.pathname.startsWith('/storage/v1/object/')) {
      throw apiError('INVALID_ARGUMENT', 'File API trả về đường dẫn lưu trữ không hợp lệ.');
    }
    return url;
  }

  async function call(uid, method, path, body, key, signal, forceRefresh = false) {
    signal?.throwIfAborted();
    const token = await getToken(uid, forceRefresh);
    signal?.throwIfAborted();
    const headers = { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' };
    if (key) headers['Idempotency-Key'] = key;
    const response = await fetchImpl(prefix + path, {
      method, headers, body: JSON.stringify(body), signal, redirect: 'error',
    });
    if (response.status === 401 && !forceRefresh) return call(uid, method, path, body, key, signal, true);
    const result = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw apiError(result.error?.code ?? 'UNAVAILABLE', result.error?.message ?? 'File API HTTP ' + response.status,
        result.error?.retryable ?? response.status >= 500);
    }
    signal?.throwIfAborted();
    return result;
  }

  return {
    async upload({ uid, documentId, courseId, file, fileName, mimeType, sizeBytes, attempt, signal, progress }) {
      if (!file || file.size !== sizeBytes) throw apiError('INVALID_ARGUMENT', 'Kích thước tệp đã thay đổi.');
      if (!attempt.bytesUploaded) {
        const digest = await crypto.subtle.digest('SHA-256', await file.arrayBuffer());
        const sha256 = Array.from(new Uint8Array(digest), (byte) => byte.toString(16).padStart(2, '0')).join('');
        attempt.intent = await call(uid, 'POST', 'upload-intent',
          { documentId, courseId, fileName, mimeType, sizeBytes, sha256 }, documentId + '-upload', signal);
        const { intentId, versionId, signedUploadUrl } = attempt.intent;
        if (attempt.intent.documentId !== documentId || !intentId || !versionId || !signedUploadUrl) {
          throw apiError('UNAVAILABLE', 'File API trả về thông tin upload chưa đầy đủ.', true);
        }
        progress(35);
        signal.throwIfAborted();
        const uploaded = await fetchImpl(signedUrl(signedUploadUrl), {
          method: 'PUT', headers: { 'Content-Type': mimeType, 'x-upsert': 'false' },
          body: file, signal, redirect: 'error',
        });
        if (!uploaded.ok) {
          const error = await uploaded.json().catch(() => ({}));
          const alreadyUploaded = [400, 409].includes(uploaded.status) &&
            ['Duplicate', 'ResourceAlreadyExists'].includes(error.error);
          if (!alreadyUploaded) throw apiError('UNAVAILABLE', 'Supabase Storage HTTP ' + uploaded.status, true);
        }
        attempt.bytesUploaded = true;
      }
      progress(90);
      const { intentId, versionId } = attempt.intent;
      await call(uid, 'POST', 'finalize', { intentId, versionId }, documentId + '-finalize', signal);
    },

    async deleteDocument({ uid, documentId, version }) {
      await call(uid, 'DELETE', encodeURIComponent(documentId), { expectedVersion: version },
        documentId + '-delete-' + version, AbortSignal.timeout(30000));
    },
  };
}
