import {
  ALLOWED_MIME_TYPES,
  DOCUMENT_LIMITS,
  ERROR_CODES,
  EXTENSION_TO_MIME,
} from './config.js';

const FORBIDDEN_NAME_CHARS = /[\\/:*?"<>|\u0000-\u001F]/;

/**
 * Lấy phần mở rộng (chữ thường, không kèm dấu chấm) của tên tệp.
 */
export function getFileExtension(fileName) {
  if (typeof fileName !== 'string') return '';
  const trimmed = fileName.trim();
  const dotIndex = trimmed.lastIndexOf('.');
  if (dotIndex <= 0 || dotIndex === trimmed.length - 1) return '';
  return trimmed.slice(dotIndex + 1).toLowerCase();
}

/**
 * Chuẩn hóa MIME type: dùng MIME trình duyệt khai báo nếu nằm trong danh sách cho phép,
 * nếu trình duyệt để trống hoặc trả application/octet-stream thì suy từ phần mở rộng.
 */
export function resolveMimeType(mimeType, fileName) {
  const normalized = (mimeType || '').trim().toLowerCase();
  if (normalized && normalized !== 'application/octet-stream') {
    return normalized;
  }
  const ext = getFileExtension(fileName);
  return EXTENSION_TO_MIME[ext] || normalized;
}

/**
 * Kiểm tra magic bytes cơ bản cho PDF, PNG, JPEG (không tin MIME client khai báo).
 * headBytes: Uint8Array | Array<number> | null | undefined
 */
export function matchesMagicBytes(mimeType, headBytes) {
  if (!headBytes || headBytes.length === 0) {
    // Nếu không đọc được bytes (ví dụ môi trường test bỏ qua headBytes), không chặn các loại không yêu cầu.
    return true;
  }
  if (mimeType === 'application/pdf') {
    // %PDF (0x25 0x50 0x44 0x46)
    return (
      headBytes.length >= 4 &&
      headBytes[0] === 0x25 &&
      headBytes[1] === 0x50 &&
      headBytes[2] === 0x44 &&
      headBytes[3] === 0x46
    );
  }
  if (mimeType === 'image/png') {
    // 89 50 4E 47 0D 0A 1A 0A
    return (
      headBytes.length >= 8 &&
      headBytes[0] === 0x89 &&
      headBytes[1] === 0x50 &&
      headBytes[2] === 0x4e &&
      headBytes[3] === 0x47 &&
      headBytes[4] === 0x0d &&
      headBytes[5] === 0x0a &&
      headBytes[6] === 0x1a &&
      headBytes[7] === 0x0a
    );
  }
  if (mimeType === 'image/jpeg') {
    // FF D8 FF
    return (
      headBytes.length >= 3 &&
      headBytes[0] === 0xff &&
      headBytes[1] === 0xd8 &&
      headBytes[2] === 0xff
    );
  }
  return true;
}

/**
 * Hàm thuần kiểm tra tệp trước khi upload (khớp quy tắc Android ValidateUpload).
 * Trả { ok: true, normalizedMime } hoặc { ok: false, code, message }.
 */
export function validateUploadFile({
  fileName,
  mimeType,
  sizeBytes,
  headBytes = null,
  limits = DOCUMENT_LIMITS,
}) {
  const trimmedName = typeof fileName === 'string' ? fileName.trim() : '';
  if (!trimmedName) {
    return {
      ok: false,
      code: ERROR_CODES.INVALID_ARGUMENT,
      message: 'Tên tệp không được để trống.',
    };
  }

  if (trimmedName.length > limits.MAX_FILE_NAME_LENGTH) {
    return {
      ok: false,
      code: ERROR_CODES.INVALID_ARGUMENT,
      message: `Tên tệp không được vượt quá ${limits.MAX_FILE_NAME_LENGTH} ký tự.`,
    };
  }

  if (FORBIDDEN_NAME_CHARS.test(trimmedName)) {
    return {
      ok: false,
      code: ERROR_CODES.INVALID_ARGUMENT,
      message: 'Tên tệp chứa ký tự không hợp lệ.',
    };
  }

  if (typeof sizeBytes !== 'number' || Number.isNaN(sizeBytes) || sizeBytes <= 0) {
    return {
      ok: false,
      code: ERROR_CODES.INVALID_ARGUMENT,
      message: 'Tệp rỗng hoặc không đọc được dung lượng.',
    };
  }

  if (sizeBytes > limits.MAX_SIZE_BYTES) {
    const limitLabel = limits.LIMIT_MIB ? `nhỏ hơn ${limits.LIMIT_MIB} MiB` : `tối đa ${formatFileSize(limits.MAX_SIZE_BYTES)}`;
    return {
      ok: false,
      code: ERROR_CODES.INVALID_ARGUMENT,
      message: `Dung lượng tệp phải ${limitLabel}.`,
    };
  }

  const normalizedMime = resolveMimeType(mimeType, trimmedName);
  if (!ALLOWED_MIME_TYPES.includes(normalizedMime)) {
    return {
      ok: false,
      code: ERROR_CODES.INVALID_ARGUMENT,
      message: 'Định dạng tệp chưa được hỗ trợ (chấp nhận PDF, JPG, PNG, TXT, DOCX, PPTX, XLSX, CSV).',
    };
  }

  if (
    (normalizedMime === 'application/pdf' ||
      normalizedMime === 'image/png' ||
      normalizedMime === 'image/jpeg') &&
    headBytes !== null &&
    !matchesMagicBytes(normalizedMime, headBytes)
  ) {
    return {
      ok: false,
      code: ERROR_CODES.INVALID_ARGUMENT,
      message: 'Nội dung tệp không khớp với định dạng khai báo (có thể tệp hỏng hoặc bị đổi đuôi).',
    };
  }

  return {
    ok: true,
    normalizedMime,
  };
}

/**
 * Định dạng dung lượng tệp thân thiện (B / KB / MB).
 */
export function formatFileSize(bytes) {
  if (typeof bytes !== 'number' || Number.isNaN(bytes) || bytes < 0) {
    return '0 B';
  }
  if (bytes < 1024) {
    return `${Math.round(bytes)} B`;
  }
  const kb = bytes / 1024;
  if (kb < 1024) {
    return `${kb.toFixed(1)} KB`;
  }
  const mb = kb / 1024;
  return `${mb.toFixed(1)} MB`;
}

/**
 * Phân loại hiển thị nhãn tệp khớp với màn 2.2 trên Android.
 */
export function getFileCategory(mimeType, fileName) {
  const mime = resolveMimeType(mimeType, fileName);
  if (mime === 'application/pdf') return { badge: 'PDF', label: 'PDF', style: 'pdf' };
  if (mime === 'image/png' || mime === 'image/jpeg') return { badge: 'IMG', label: 'Ảnh', style: 'img' };
  if (mime === 'text/plain') return { badge: 'TXT', label: 'Văn bản', style: 'txt' };
  return { badge: 'DOC', label: 'Khác', style: 'other' };
}

/**
 * Tạo storagePath chuẩn theo Agent.md mục 5.1:
 * users/{uid}/documents/{documentId}/original.<ext>
 */
export function buildStoragePath(uid, documentId, fileName) {
  const ext = getFileExtension(fileName) || 'bin';
  return `users/${uid}/documents/${documentId}/original.${ext}`;
}
