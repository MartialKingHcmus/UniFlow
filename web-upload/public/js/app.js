import { DOCUMENT_LIMITS, USE_MOCK } from './config.js';
import { createAuthService, MOCK_ACCOUNTS } from './auth.js';
import { createDocumentService } from './documents.js';
import { createUploaderService, UPLOAD_TASK_STATE } from './uploader.js';
import { createFileApi } from './file-api.js';
import { createFirebaseAuth, createFirestoreDocuments, FIREBASE_SETTINGS } from './firebase-client.js';
import { formatFileSize, getFileCategory } from './validator.js';

const settings = USE_MOCK ? null : FIREBASE_SETTINGS;
const authService = settings ? createFirebaseAuth(settings) : createAuthService({ useMock: USE_MOCK });
const fileApi = settings && createFileApi({ endpoint: settings.endpoint, getToken: authService.token });
const documentService = settings ? createFirestoreDocuments({ settings, auth: authService, fileApi })
  : createDocumentService({ useMock: USE_MOCK });
const uploaderService = createUploaderService({ useMock: USE_MOCK, documentService, fileApi });

let courses = [];
let selectedCourseId = '';
let documentRevision = 0;
let completedUploads = new Set();
let courseRevision = 0;
let uploadSession = null;
let toastTimer = null;

// DOM references
const mockBanner = document.getElementById('mockBanner');
const loginSection = document.getElementById('loginSection');
const workspaceSection = document.getElementById('workspaceSection');
const userChip = document.getElementById('userChip');
const userEmailEl = document.getElementById('userEmail');
const userUidEl = document.getElementById('userUid');
const logoutBtn = document.getElementById('logoutBtn');

const loginForm = document.getElementById('loginForm');
const emailInput = document.getElementById('emailInput');
const passwordInput = document.getElementById('passwordInput');
const loginErrorEl = document.getElementById('loginError');
const quickAnBtn = document.getElementById('quickAnBtn');
const quickOtherBtn = document.getElementById('quickOtherBtn');

const courseSelect = document.getElementById('courseSelect');
const courseDocCount = document.getElementById('courseDocCount');
const dropZone = document.getElementById('dropZone');
const fileInput = document.getElementById('fileInput');
const browseBtn = document.getElementById('browseBtn');
const limitHintEl = document.getElementById('limitHint');

const uploadQueueSection = document.getElementById('uploadQueueSection');
const uploadQueueList = document.getElementById('uploadQueueList');
const clearFinishedBtn = document.getElementById('clearFinishedBtn');

const documentListEl = document.getElementById('documentList');
const emptyStateEl = document.getElementById('emptyState');

const mockFailUploadCheckbox = document.getElementById('mockFailUpload');
const mockFailMetadataCheckbox = document.getElementById('mockFailMetadata');
const resetDemoBtn = document.getElementById('resetDemoBtn');
const mockToolsPanel = document.getElementById('mockToolsPanel');

const toastEl = document.getElementById('toast');

function showToast(message, variant = 'info') {
  toastEl.textContent = message;
  toastEl.className = `toast toast--${variant} is-visible`;
  if (toastTimer) clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    toastEl.classList.remove('is-visible');
  }, 4200);
}

function formatDate(isoString) {
  const d = new Date(isoString);
  if (Number.isNaN(d.getTime())) return '';
  return d.toLocaleDateString('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  });
}

function populateCourses() {
  courseSelect.replaceChildren();
  for (const course of courses) {
    const opt = document.createElement('option');
    opt.value = course.courseId;
    opt.textContent = `${course.code} · ${course.title}`;
    courseSelect.appendChild(opt);
  }
  courseSelect.value = selectedCourseId;
}

async function renderDocuments() {
  const user = authService.getCurrentUser();
  if (!user) return;

  const revision = ++documentRevision;
  const session = uploadSession;
  const result = await documentService.listReadyDocuments({
    uid: user.uid,
    courseId: selectedCourseId,
  });

  if (documentRevision !== revision || session !== uploadSession) return;
  documentListEl.replaceChildren();

  if (!result.ok) {
    emptyStateEl.hidden = false;
    emptyStateEl.textContent = result.message;
    courseDocCount.textContent = '0 tài liệu';
    return;
  }

  const items = result.items;
  courseDocCount.textContent = `${items.length} tài liệu READY`;

  if (items.length === 0) {
    emptyStateEl.hidden = false;
    emptyStateEl.textContent = 'Môn học này chưa có tài liệu READY nào. Kéo thả tệp vào vùng bên trên để tải lên.';
    return;
  }

  emptyStateEl.hidden = true;

  for (const doc of items) {
    const category = getFileCategory(doc.mimeType, doc.fileName);

    const row = document.createElement('li');
    row.className = 'doc-row';

    const icon = document.createElement('div');
    icon.className = `file-badge file-badge--${category.style}`;
    icon.textContent = category.badge;
    icon.setAttribute('aria-hidden', 'true');

    const info = document.createElement('div');
    info.className = 'doc-row__info';

    const nameEl = document.createElement('div');
    nameEl.className = 'doc-row__name';
    nameEl.textContent = doc.fileName;

    const metaEl = document.createElement('div');
    metaEl.className = 'doc-row__meta';

    const tagEl = document.createElement('span');
    tagEl.className = 'doc-row__tag';
    tagEl.textContent = category.label;

    const detailsEl = document.createElement('span');
    detailsEl.textContent = `${formatFileSize(doc.sizeBytes)} · ${formatDate(doc.createdAt)}`;

    metaEl.append(tagEl, detailsEl);
    info.append(nameEl, metaEl);

    const actions = document.createElement('div');
    actions.className = 'doc-row__actions';

    const deleteBtn = document.createElement('button');
    deleteBtn.type = 'button';
    deleteBtn.className = 'btn btn--ghost-danger';
    deleteBtn.textContent = 'Xóa';
    deleteBtn.addEventListener('click', async () => {
      const confirmed = window.confirm(`Xóa tài liệu "${doc.fileName}" khỏi danh sách?`);
      if (!confirmed) return;
      const res = await documentService.deleteDocument({
        uid: user.uid,
        documentId: doc.documentId,
        version: doc.version,
      });
      if (session !== uploadSession) return;
      if (res.ok) {
        showToast(`Đã xóa "${doc.fileName}".`, 'success');
      } else {
        showToast(res.message, 'error');
      }
    });

    actions.appendChild(deleteBtn);
    row.append(icon, info, actions);
    documentListEl.appendChild(row);
  }
}

function renderUploadQueue(tasks) {
  uploadQueueList.replaceChildren();
  if (!tasks || tasks.length === 0) {
    uploadQueueSection.hidden = true;
    return;
  }

  uploadQueueSection.hidden = false;

  const hasFinished = tasks.some(
    (t) => t.state === UPLOAD_TASK_STATE.SUCCESS || t.state === UPLOAD_TASK_STATE.CANCELLED,
  );
  clearFinishedBtn.hidden = !hasFinished;

  for (const task of tasks) {
    const item = document.createElement('li');
    item.className = `queue-item queue-item--${task.state.toLowerCase()}`;

    const topRow = document.createElement('div');
    topRow.className = 'queue-item__top';

    const title = document.createElement('div');
    title.className = 'queue-item__name';
    title.textContent = `${task.fileName} (${formatFileSize(task.sizeBytes)})`;

    const statusBadge = document.createElement('span');
    statusBadge.className = 'queue-item__status';
    if (task.state === UPLOAD_TASK_STATE.VALIDATING) {
      statusBadge.textContent = 'Đang kiểm tra…';
    } else if (task.state === UPLOAD_TASK_STATE.UPLOADING) {
      statusBadge.textContent = `Đang tải ${task.progress}%`;
    } else if (task.state === UPLOAD_TASK_STATE.SUCCESS) {
      statusBadge.textContent = 'Hoàn tất (READY)';
    } else if (task.state === UPLOAD_TASK_STATE.CANCELLED) {
      statusBadge.textContent = 'Đã hủy';
    } else {
      statusBadge.textContent = 'Thất bại';
    }

    topRow.append(title, statusBadge);
    item.appendChild(topRow);

    if (
      task.state === UPLOAD_TASK_STATE.UPLOADING ||
      task.state === UPLOAD_TASK_STATE.VALIDATING ||
      task.state === UPLOAD_TASK_STATE.SUCCESS
    ) {
      const track = document.createElement('div');
      track.className = 'progress-track';
      track.setAttribute('role', 'progressbar');
      track.setAttribute('aria-valuemin', '0');
      track.setAttribute('aria-valuemax', '100');
      track.setAttribute('aria-valuenow', String(task.progress));

      const fill = document.createElement('div');
      fill.className = 'progress-fill';
      fill.style.width = `${task.progress}%`;
      track.appendChild(fill);
      item.appendChild(track);
    }

    if (task.errorMessage) {
      const err = document.createElement('p');
      err.className = 'queue-item__error';
      err.textContent = task.errorMessage;
      item.appendChild(err);
    }

    const actions = document.createElement('div');
    actions.className = 'queue-item__actions';

    if (
      task.state === UPLOAD_TASK_STATE.UPLOADING ||
      task.state === UPLOAD_TASK_STATE.VALIDATING
    ) {
      const cancelBtn = document.createElement('button');
      cancelBtn.type = 'button';
      cancelBtn.className = 'btn btn--secondary btn--sm';
      cancelBtn.textContent = 'Hủy';
      cancelBtn.addEventListener('click', () => {
        uploaderService.cancel(task.taskId);
      });
      actions.appendChild(cancelBtn);
    } else if (task.state === UPLOAD_TASK_STATE.FAILED) {
      if (task.canRetry) {
        const retryBtn = document.createElement('button');
        retryBtn.type = 'button';
        retryBtn.className = 'btn btn--primary btn--sm';
        retryBtn.textContent = 'Thử lại';
        retryBtn.addEventListener('click', async () => {
          await uploaderService.retry(task.taskId);
          const updated = uploaderService.getTasks().find((t) => t.taskId === task.taskId);
          if (updated?.state === UPLOAD_TASK_STATE.SUCCESS) {
            showToast(`Đã tải lên "${updated.fileName}" thành công.`, 'success');
          }
        });
        actions.appendChild(retryBtn);
      }
      const dismissBtn = document.createElement('button');
      dismissBtn.type = 'button';
      dismissBtn.className = 'btn btn--ghost btn--sm';
      dismissBtn.textContent = 'Đóng';
      dismissBtn.addEventListener('click', () => uploaderService.dismissTask(task.taskId));
      actions.appendChild(dismissBtn);
    }

    if (actions.childElementCount > 0) {
      item.appendChild(actions);
    }

    uploadQueueList.appendChild(item);
  }
}

async function handleSelectedFiles(fileList) {
  const session = uploadSession;
  if (!session) {
    showToast('Vui lòng đăng nhập trước khi tải tài liệu lên.', 'error');
    return;
  }
  const files = Array.from(fileList || []);
  if (files.length === 0) return;

  const courseId = selectedCourseId;
  if (!courseId) {
    showToast('Hãy chọn môn học trước khi tải tài liệu.', 'error');
    return;
  }
  const revision = courseRevision;
  const isCurrentCourse = () => courseRevision === revision;
  for (const file of files) {
    let upload;
    try {
      upload = await uploaderService.enqueueFile(file, { session, courseId, isCurrentCourse });
    } catch {
      if (!uploaderService.isCurrentSession(session) || !isCurrentCourse()) return;
      showToast('Không thể đọc tệp đã chọn. Vui lòng chọn lại.', 'error');
      continue;
    }
    if (!upload) return;

    const { taskId, promise } = upload;
    promise.then(() => {
      const doneTask = uploaderService.getTasks().find((t) => t.taskId === taskId);
      if (!doneTask) return;
      if (doneTask.state === UPLOAD_TASK_STATE.SUCCESS) {
        showToast(`Đã tải lên "${doneTask.fileName}".`, 'success');
      } else if (doneTask.state === UPLOAD_TASK_STATE.FAILED) {
        showToast(doneTask.errorMessage || `Tải lên "${doneTask.fileName}" thất bại.`, 'error');
      }
    });
  }
}

// Event bindings
loginForm.addEventListener('submit', async (event) => {
  event.preventDefault();
  loginErrorEl.hidden = true;
  const res = await authService.signIn({
    email: emailInput.value,
    password: passwordInput.value,
  });
  if (!res.ok) {
    loginErrorEl.textContent = res.message;
    loginErrorEl.hidden = false;
  } else {
    showToast(`Đăng nhập thành công (${res.user.email}).`, 'success');
  }
});

quickAnBtn.addEventListener('click', async () => {
  const res = await authService.signIn({ uid: MOCK_ACCOUNTS[0].uid });
  if (res.ok) showToast(`Đang dùng phiên minh họa: ${res.user.email}`, 'info');
});

quickOtherBtn.addEventListener('click', async () => {
  const res = await authService.signIn({ uid: MOCK_ACCOUNTS[1].uid });
  if (res.ok) showToast(`Đã chuyển sang tài khoản khác (${res.user.uid}).`, 'info');
});

logoutBtn.addEventListener('click', async () => {
  await authService.signOut();
  showToast('Đã đăng xuất.', 'info');
});

courseSelect.addEventListener('change', () => {
  selectedCourseId = courseSelect.value;
  courseRevision += 1;
  renderDocuments();
});

browseBtn.addEventListener('click', () => fileInput.click());

fileInput.addEventListener('change', () => {
  handleSelectedFiles(fileInput.files);
  fileInput.value = '';
});

dropZone.addEventListener('dragover', (event) => {
  event.preventDefault();
  dropZone.classList.add('is-dragover');
});

dropZone.addEventListener('dragleave', () => {
  dropZone.classList.remove('is-dragover');
});

dropZone.addEventListener('drop', (event) => {
  event.preventDefault();
  dropZone.classList.remove('is-dragover');
  if (event.dataTransfer?.files) {
    handleSelectedFiles(event.dataTransfer.files);
  }
});

dropZone.addEventListener('keydown', (event) => {
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault();
    fileInput.click();
  }
});

clearFinishedBtn.addEventListener('click', () => uploaderService.clearFinished());

mockFailUploadCheckbox.addEventListener('change', () => {
  uploaderService.behavior.failUpload = mockFailUploadCheckbox.checked;
});

mockFailMetadataCheckbox.addEventListener('change', () => {
  uploaderService.behavior.failMetadataAfterUpload = mockFailMetadataCheckbox.checked;
});

resetDemoBtn.addEventListener('click', () => {
  documentService.resetDemoData();
  showToast('Đã khôi phục danh sách tài liệu mẫu.', 'info');
});

// Init
document.getElementById('demoEntry').hidden = USE_MOCK || Boolean(settings);
document.getElementById('demoLoginDivider').hidden = !USE_MOCK;
document.getElementById('demoLoginButtons').hidden = !USE_MOCK;
if (settings) {
  document.getElementById('loginTitle').textContent = 'Đăng nhập UniFlow';
  document.getElementById('loginDescription').textContent = 'Dùng tài khoản UniFlow để tải tài liệu theo môn học.';
  emailInput.value = '';
  emailInput.placeholder = 'Email sinh viên';
  passwordInput.value = '';
  passwordInput.placeholder = 'Nhập mật khẩu';
}
mockBanner.hidden = !USE_MOCK;
mockToolsPanel.hidden = !USE_MOCK;
limitHintEl.textContent = `Hỗ trợ PDF, JPG, PNG, TXT, DOCX, PPTX, XLSX, CSV · Dung lượng < ${DOCUMENT_LIMITS.LIMIT_MIB} MiB`;

populateCourses();

documentService.subscribe(() => renderDocuments());
uploaderService.subscribe((tasks) => {
  renderUploadQueue(tasks);
  if (settings) {
    const finished = tasks.filter((task) => task.state === UPLOAD_TASK_STATE.SUCCESS);
    if (finished.some((task) => !completedUploads.has(task.taskId))) renderDocuments();
    completedUploads = new Set(finished.map((task) => task.taskId));
  }
});

authService.onAuthStateChanged(async (user) => {
  uploadSession = uploaderService.setAccount(user?.uid);
  const session = uploadSession;
  courseRevision++;
  courses = [];
  selectedCourseId = '';
  populateCourses();
  courseDocCount.textContent = '0 tài liệu';
  clearTimeout(toastTimer);
  toastEl.textContent = '';
  toastEl.classList.remove('is-visible');
  documentListEl.replaceChildren();
  fileInput.value = '';
  userEmailEl.textContent = '';
  userUidEl.textContent = '';
  const signedIn = Boolean(user);
  loginSection.hidden = !(USE_MOCK || settings) || signedIn;
  workspaceSection.hidden = !signedIn;
  userChip.hidden = !signedIn;

  if (signedIn) {
    userEmailEl.textContent = user.email;
    userUidEl.textContent = `UID: ${user.uid}`;
    try {
      const items = await documentService.listCourses(user.uid);
      if (session !== uploadSession) return;
      courses = items;
      selectedCourseId = courses[0]?.courseId ?? '';
      populateCourses();
      renderDocuments();
      if (!courses.length) showToast('Chưa có môn học. Hãy thêm môn trong UniFlow.', 'info');
    } catch {
      if (session === uploadSession) showToast('Không thể tải danh sách môn học.', 'error');
    }
  }
});
