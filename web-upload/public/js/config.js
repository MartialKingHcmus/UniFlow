/**
 * UniFlow Web Upload — Configuration (F2.04, TV2)
 *
 * MOCK MODE: USE_MOCK = true.
 * Không import Firebase SDK từ CDN và không gọi mạng ở chế độ mock.
 * Khi chuyển sang Firebase thật: đặt USE_MOCK = false và điền giá trị cục bộ trong firebase-config.js.
 */

export const USE_MOCK = true;

/**
 * Giới hạn dung lượng duy nhất — khớp với DocumentLimits trên Android và firebase/storage.rules (< 20 MiB).
 */
export const DOCUMENT_LIMITS = Object.freeze({
  MAX_SIZE_BYTES: 20 * 1024 * 1024 - 1, // < 20 MiB (khớp firebase/storage.rules)
  LIMIT_MIB: 20,
  MAX_FILE_NAME_LENGTH: 120,
});

export const ALLOWED_MIME_TYPES = Object.freeze([
  'application/pdf',
  'image/jpeg',
  'image/png',
  'text/plain',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  'application/vnd.openxmlformats-officedocument.presentationml.presentation',
  'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  'text/csv',
]);

export const EXTENSION_TO_MIME = Object.freeze({
  pdf: 'application/pdf',
  jpg: 'image/jpeg',
  jpeg: 'image/jpeg',
  png: 'image/png',
  txt: 'text/plain',
  docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  pptx: 'application/vnd.openxmlformats-officedocument.presentationml.presentation',
  xlsx: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  csv: 'text/csv',
});

export const DOCUMENT_STATUS = Object.freeze({
  PENDING: 'PENDING',
  READY: 'READY',
  FAILED: 'FAILED',
  DELETING: 'DELETING',
});

export const ERROR_CODES = Object.freeze({
  UNAUTHENTICATED: 'UNAUTHENTICATED',
  PERMISSION_DENIED: 'PERMISSION_DENIED',
  INVALID_ARGUMENT: 'INVALID_ARGUMENT',
  NOT_FOUND: 'NOT_FOUND',
  RESOURCE_EXHAUSTED: 'RESOURCE_EXHAUSTED',
  UNAVAILABLE: 'UNAVAILABLE',
});

export const DEFAULT_MOCK_BEHAVIOR = Object.freeze({
  failUpload: false,
  failMetadataAfterUpload: false,
  stepDelayMs: 260,
});
