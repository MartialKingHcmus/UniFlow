# UniFlow — SCHEMA V2 (Nguồn đặc tả dữ liệu hiện hành)

**Ngày chốt bản nháp V2:** 21/12/2026  
**Phạm vi:** 5 phân hệ, **25 nghiệp vụ cốt lõi (`01–25`)**  
**Hạ tầng mục tiêu:** Firebase Auth + Cloud Firestore (**Spark**) + Supabase Storage Free (**private**) + Supabase Edge Functions & Cron + Android local cache theo UID  
**Quan hệ với schema v0:** Các file `academic-events.md`, `academic-performance.md`, `career-and-opportunities.md`, `conventions.md`, `courses-and-semesters.md`, `documents.md`, `notifications.md`, `projects-and-tasks.md`, `timetable-class-events.md` được giữ lại làm **tham chiếu lịch sử v0** (truy vết PR/code cũ trên `origin/develop @ 6460d7a`). Mọi triển khai mới cho 25 nghiệp vụ phải bám tài liệu này.

---

## 1. Quy ước toàn cục (áp dụng mọi collection)

| Khía cạnh | Quy ước V2 bắt buộc |
|---|---|
| **ID ổn định** | Dùng Firestore document ID / UUID / hash định danh nguồn ổn định. **Không dùng tiêu đề, tên môn, email hoặc `deadlineDate` làm khóa chính.** |
| **Timestamp & Timezone** | Instant lưu UTC (`Timestamp` Firestore hoặc ISO-8601 `Z` trên Edge JSON). Sự kiện chỉ có ngày (date-only) lưu `YYYY-MM-DD` kèm `zoneId` IANA (ví dụ `Asia/Ho_Chi_Minh`); **không tự gán `00:00Z` gây lệch ngày.** |
| **Null vs 0 / False** | Thiếu dữ liệu luôn là `null` (`score: null`, `capacityHours: null`, `gpa: null`), **tuyệt đối không ép về `0`**. Chưa bật consent luôn là `false`. |
| **Version & Concurrency** | Thực thể có chỉnh sửa đồng thời phải có `version: number` (hoặc `draftRevision: number`) tăng đơn điệu, kiểm tra lạc quan qua `expectedVersion` / `expectedRevision` trong Firestore transaction → xung đột trả `409 STALE_VERSION` / `REVISION_CONFLICT`. |
| **Idempotency** | Mọi mutation tạo tài nguyên mới hoặc chuyển đổi chéo phân hệ (`upload-intent`, `finalize`, `createPackSnapshot`, `convertActionToTask`, `promoteRequirementsToPlan`, `convertQuickCapture`, `createPortfolioVersion`) dùng ledger `Idempotency-Key` (`requestId` hoặc hash nghiệp vụ ổn định). |
| **Cross-service Atomicity** | **Không tồn tại transaction nguyên tử xuyên Firestore và Supabase Storage.** Mọi thao tác file phải qua vòng đời `PENDING → VERIFYING → READY | FAILED` + Cron `cleanup-orphans` có lease. |
| **Ownership & Quyền** | Dữ liệu cá nhân dưới `users/{uid}/...` bắt buộc `request.auth.uid == uid`. Dữ liệu nhóm (`projects/{projectId}/...`) và gói chia sẻ (`studyPacks/{packId}/...`) đọc theo membership/grant hiện tại, ghi qua **Supabase Edge** (không mở client write cho dữ liệu nhóm). **Firestore Rules KHÔNG tự áp cho Supabase Storage.** |
| **Delete, Revoke & Retention** | Xóa file cloud bị chặn (`409 REFERENCED`) nếu còn được tham chiếu bởi Submission/Pack/Conduct/CV; hỗ trợ tombstone (`deletedAt`). Revoke ngăn cấp Signed URL mới ngay sau commit, nhưng **không thu hồi được file người dùng đã tải offline hoặc URL cũ chưa hết TTL**. |
| **Offline Sync & Cache** | Firestore SDK bật offline cache owner-scoped. Bytes tài liệu lưu riêng tại Android `filesDir/cache_uid_{uid}/{docId}_v{version}.bin`, tách khỏi `DataStore` settings. Đăng xuất/đổi tài khoản bắt buộc hủy listeners/jobs UID cũ và ẩn/xóa cache theo chính sách bảo mật. |
| **Migration từ v0** | Giữ nguyên đường dẫn hiện hữu đã có code (`users/{uid}/events`, `users/{uid}/documents`, `projects/{projectId}`, `projects/{projectId}/members`, `projects/{projectId}/tasks`, `opportunities`) và **mở rộng trường tương thích ngược** (`optional`/nullable với bản ghi cũ). |

---

## 2. Phân hệ TV1 — Kế hoạch & Thời gian cá nhân (`01–05`, Không AI)

### `01` Thời khóa biểu & ngoại lệ buổi học (`users/{uid}/events`, `exceptions`)
- **Collection:** `users/{uid}/events/{eventId}` (tương thích `timetable-class-events.md`).
  - Required: `type` (`CLASS|EXAM|MEETING|MAKEUP`), `title: string`, `startAt: Timestamp`, `endAt: Timestamp`, `timezone: string (IANA)`, `sourceType` (`TIMETABLE|EXTERNAL|PROJECT|CAREER`), `sourceId: string`, `version: number`, `createdAt`, `updatedAt`.
  - Required với `type == CLASS`: `semesterId`, `courseId`, `weekday: 1..7`, `startMinute: 0..1439`, `endMinute: 1..1440`, `room: string`, `effectiveFrom: YYYY-MM-DD`, `effectiveUntil: YYYY-MM-DD`, `repeatsWeekly: boolean` (hỗ trợ ca qua nửa đêm khi `endTime <= startTime` → cộng +1 ngày cho `end`).
  - Validation: `isValidIanaTimezone(timezone)`, `effectiveUntil >= effectiveFrom`, `endAt > startAt`, owner-only (`uid == auth.uid`).
- **Subcollection:** `users/{uid}/events/{eventId}/exceptions/{occurrenceDate}` (ID là `YYYY-MM-DD`).
  - Fields: `kind: MODIFIED|CANCELLED`, `newStartAt: Timestamp|null`, `newEndAt: Timestamp|null`, `newRoom: string|null`, `note: string|null`, `updatedAt: Timestamp`.
  - Khi ghi ngoại lệ lần đầu, tạo marker `events/{eventId}/lifecycle/exception-history` với `{ registered: true }` trong cùng batch. Khi marker đã tồn tại, chỉ ghi ngoại lệ. Rules kiểm tra parent và marker sau batch.
  - Parent đã có marker giữ loại `CLASS/TIMETABLE` và chỉ được tạo lại với ID mới sau khi xóa. Xóa parent làm các ngoại lệ cũ không còn đọc được. Owner vẫn có thể xóa các ngoại lệ theo ID đã biết. Marker bất biến và được giữ lại sau cleanup. Dữ liệu thử trước khi có marker phải xóa hoặc di trú có kiểm tra trước khi sử dụng.
- **State machine:** `SCHEDULED → MODIFIED | CANCELLED` (trên từng buổi); chuỗi gốc giữ nguyên.

### `02` Deadline & Workload (`users/{uid}/deadlines`, `workItemRefs`)
- **Collection:** `users/{uid}/deadlines/{deadlineId}` (owner-only).
  - Fields: `title: string`, `courseId: string|null`, `dueAt: Timestamp|null`, `dueDate: YYYY-MM-DD|null`, `timezone: string`, `estimatedMinutes: number (>0)`, `remainingMinutes: number (>=0)`, `importance: 1..5`, `status: OPEN|DONE|CANCELLED`, `sourceType: PERSONAL|PROJECT|CAREER|QUIZ_REVIEW|GOAL`, `sourceId: string|null`, `version: number`, `updatedAt`.
  - `OVERDUE` là thuộc tính **tính động**, không lưu cứng. `cumulativeShortfall` chỉ cộng dồn các bản ghi `status == "OPEN"`; khi `remainingMinutes <= 0` thì `risk = 0.0`.
- **Projection chỉ đọc:** `users/{uid}/workItemRefs/{sourceKey}` (từ TV3/TV5/TV2).

### `03` Time Blocking & Slot đã tiêu thụ (`users/{uid}/studyBlocks`, `plannerSettings`)
- **Collection:** `users/{uid}/studyBlocks/{blockId}` (owner-only).
  - Fields: `deadlineId: string|null`, `startAt: Timestamp`, `endAt: Timestamp`, `durationMinutes: number (>0)`, `status: DRAFT|SCHEDULED|LOCKED|DONE|SKIPPED|REJECTED`, `locked: boolean (default false)`, `planBatchId: string`, `planVersion: number`, `source: AUTO|MANUAL`, `requiredBreakAfterMinutes: number (>=0)`, `updatedAt`.
  - Slot đã tiêu thụ (`free` bị trừ `block + requiredBreak`) được tính lại từ các block `SCHEDULED|LOCKED|DONE` mỗi lần re-plan; phần `DONE` không bị trừ hai lần.
- **Collection:** `users/{uid}/plannerSettings/default`
  - Fields: `availableWindows[]`, `quietHours[]`, `minBlockMinutes (>=15, default 30)`, `maxBlockMinutes (>=minBlock, default 60)`, `breakMinutes (>=0, default 10)`, `calendarVersion: number`.
- **Concurrency:** Khi `confirm(preview)`, bắt buộc so sánh `preview.planVersion == currentCalendarAndTaskVersion`; lệch → `STALE_PREVIEW_REPLAN`.

### `04` External Calendar Identity & Cancellation (`users/{uid}/externalSources`, `externalEvents`)
- **Collection:** `users/{uid}/externalSources/{sourceId}` (owner-only; **không lưu OAuth token thô trên Firestore**).
  - Fields: `type: CALENDAR_PROVIDER|ICS_FILE|ICS_SUBSCRIPTION|MS_GRAPH`, `displayName: string`, `remoteCalendarId: string|null`, `lastCursor: string|null`, `etag: string|null`, `lastSyncAt: Timestamp|null`, `status: CONNECTED|SYNCING|ERROR|DISCONNECTED`, `lastErrorCode: string|null`, `updatedAt`.
- **Collection:** `users/{uid}/externalEvents/{sourceKey}` (ID ổn định = `sha256(sourceId + "|" + externalUid + "|" + (recurrenceId ?? "MASTER"))`).
  - Fields: `sourceId`, `externalUid`, `recurrenceId: string|null`, `revision: number|string`, `timezone: string`, `startAt: Timestamp`, `endAt: Timestamp`, `title: string`, `contentHash: string`, `isCancelled: boolean`, `tombstoneAt: Timestamp|null`, `linkedEventId: string|null`, `updatedAt`.
  - Quy tắc xóa: Chỉ đánh dấu tombstone khi nguồn trả `isCancelled == true` hoặc **snapshot đầy đủ mọi trang (`complete == true`)** xác nhận mất mục; lỗi fetch/401/500 giữ nguyên dữ liệu & cursor cũ.

### `05` Widget, Wallpaper & Quick Capture (`users/{uid}/widgetConfigs`, `quickCaptures`)
- `users/{uid}/widgetConfigs/default`: `showDetails: boolean (default false)`, `hiddenSourceTypes[]`, `backgroundStyle`, `accentColor`, `density`, `updatedAt`. (Mirror sang Android `DataStore` để render offline.)
- `users/{uid}/quickCaptures/{captureId}`: `rawText: string`, `status: DRAFT|CONVERTED_EVENT|CONVERTED_DEADLINE|CONVERTED_REMINDER|DISCARDED`, `convertedRef: string|null`, `requestId: string|null`, `createdAt`, `updatedAt`. Chuyển đổi chạy transaction kiểm `status == "DRAFT"` chống bấm đôi.

---

## 3. Phân hệ TV2 — Tài liệu & Hỗ trợ học tập (`06–10`, AI tại `08, 09`)

### `06` Workspace Tài liệu & File Lifecycle (`users/{uid}/documents`, `versions`, Supabase private)
- **Bucket Supabase private:** `uniflow-private`
  - Tài liệu cá nhân: `users/{uid}/docs/{docId}/v{version}/{sha8}_{safeName}`
  - Snapshot gói ôn: `packs/{packId}/snapshots/{snapshotId}/{itemId}_{safeName}`
  - Submission đồ án: `projects/{projectId}/tasks/{taskId}/submissions/v{version}/{fileId}_{safeName}`
  - CTĐT: `users/{uid}/curriculum/{curriculumVersionId}/{fileId}_{safeName}`
  - Rèn luyện: `users/{uid}/conduct/{termId}/{evidenceId}.webp`
  - CV/Chứng chỉ: `users/{uid}/career/{kind}/{versionId}/{fileId}_{safeName}`
- **Collection:** `users/{uid}/documents/{docId}` (owner-only; **cấm lưu Base64 & signed URL vĩnh viễn**).
  - Fields: `ownerUid`, `courseId: string|null`, `topic: string|null`, `docType: string`, `tags[]`, `currentVersionId: string|null`, `status: PENDING|READY|FAILED|DELETING|DELETED`, `lastPage: number (default 1)`, `scrollOffset: number (default 0)`, `deletedAt: Timestamp|null`, `updatedAt`.
- **Subcollection:** `users/{uid}/documents/{docId}/versions/{versionId}`
  - Fields: `provider: "SUPABASE"`, `objectPath: string (server-generated)`, `fileName`, `mimeType`, `sizeBytes: number (>=0)`, `sha256: string`, `uploadIntentKey: string`, `finalizeKey: string|null`, `status: INTENT_CREATED|PENDING|VERIFYING|READY|FAILED|ORPHAN_CANDIDATE|DELETING|DELETED`, `expiresAt: Timestamp|null`, `createdAt`.
- **State machine:** `INTENT_CREATED → PENDING → VERIFYING → READY | FAILED → ORPHAN_CANDIDATE → DELETED` (hoặc `READY → DELETING → DELETED` khi không còn tham chiếu).

### `07` Ghi chú neo nguồn (`users/{uid}/notes`)
- Required: `ownerUid: string`, `topic: string`, `title: string`, `body: string`, `status: UNRESOLVED|REVIEW_NEEDED|CLARIFIED`, `version: number`, `createdAt`, `updatedAt`.
- Nullable: `courseId: string|null`, `docId: string|null`, `sourceVersionId: string|null` (null-safe với ghi chú độc lập), `pageNumber: number|null`, `anchorQuote: string|null`, `fromTutorSessionId: string|null`.
- Validation & Quyền: owner-only; `pageNumber >= 1` khi `docId != null`; `body` không rỗng.
- Lifecycle & Concurrency: `UNRESOLVED ↔ REVIEW_NEEDED ↔ CLARIFIED`; giữ `sourceVersionId` bất biến để không lệch số trang khi tài liệu gốc tăng lên `v2`; xóa tài liệu gốc không xóa ghi chú (hiện cảnh báo nguồn đã xóa).

### `08` AI Tutor Citation & Mức độ hỗ trợ luận điểm (`users/{uid}/tutorSessions`)
- Fields: `ownerUid`, `docId`, `sourceVersionId`, `pageRanges[]`, `mode: QA|SELF_EXPLAIN`, `revisions[]` (`rev`, `studentText`, `feedback { correct[], missing[], possibleMisconception[] }`, `createdAt`), `citations[]`, `promotedNoteId: string|null`, `createdAt`, `updatedAt`.
- **Mỗi phần tử `citations[]`:**
  - `docId: string`, `versionId: string`, `page: number`, `excerpt: string`, `matchScore: number (0..1)`,
  - `excerptCheckStatus: EXCERPT_FOUND|EXCERPT_NOT_CONFIRMED|UNVERIFIED_PAGE_MISSING` *(tên chính xác đã chuẩn hóa — KHÔNG ghi chung là VERIFIED luận điểm)*,
  - `claimSupportStatus: USER_CONFIRMED_SUPPORTED|USER_FLAGGED_WEAK|UNREVIEWED (default UNREVIEWED)` *(mức độ hỗ trợ luận điểm phải do người học tự đối chiếu và xác nhận)*.
- **Cache AI server:** khóa `(uid, docId, sourceVersionId, pageRange, operation, promptVersion)`; vô hiệu ngay khi nguồn bị revoke.

### `09` Quiz & Knowledge Gap (`users/{uid}/quizzes`, `quizAttempts`, `flashcards`)
- `quizzes/{quizId}`: `courseId`, `title`, `questions[]`, `status: DRAFT|PUBLISHED`, `sourceType: MANUAL|AI_DRAFT`, `updatedAt`.
- `quizAttempts/{attemptId}`: `quizId`, `answers[]`, `score`, `answeredAt` (**luôn private, cấm đưa vào Study Pack `10`**).
- `flashcards/{cardId}` (phụ trợ): `courseId`, `topic`, `front`, `back`, `intervalDays`, `nextReviewAt`.
- Gap computation guard: `halfLifeDays > 0`, `minSamples >= 1` (mặc định `3`), `wSum > 0` else `INSUFFICIENT_DATA`.

### `10` Review Pack Snapshot & Lifecycle (`studyPacks`, `snapshots`, `grants`)
- **Collection:** `studyPacks/{packId}`: `ownerUid`, `title`, `status: DRAFT|PUBLISHED|ARCHIVED`, `latestSnapshotId: string|null`, `updatedAt`.
- **Subcollection:** `studyPacks/{packId}/snapshots/{snapshotId}` (**bất biến**; ID tạo bằng `reserveStableSnapshotId(packId, idempotencyKey)` chống sinh trùng khi retry).
  - Fields: `ownerUid`, `versionNumber: number`, `immutable: true`, `items[]` (quiz đã strip `quizAttempts`), `sourceStates{}`, `idempotencyKey`, `createdAt`.
- **Subcollection:** `studyPacks/{packId}/grants/{targetUid}` (chỉ Edge ghi):
  - Fields: `targetUid`, `snapshotId`, `rights[]` (`READ|DOWNLOAD`), `status: ACTIVE|REVOKED|EXPIRED`, `grantVersion: number`, `expiresAt: Timestamp|null`, `revokedAt: Timestamp|null`, `updatedAt`.

---

## 4. Phân hệ TV3 — Đồ án & Cộng tác nhóm (`11–15`, AI tại `11, 15`)

> **Tất cả mutation nhóm đi qua Supabase Edge `POST /v1/projects/command`** (transaction kiểm role hiện tại + `expectedVersion` + operation ledger). Đọc realtime qua Firestore SDK theo `projects/{projectId}/members/{uid}`.

### `11` Requirements & Traceability (`projects/{projectId}/requirements`, `milestones`, `deliverables`)
- Required: `title: string`, `acceptanceCriteria: string[] (>=1 khi CONFIRMED)`, `priority: HIGH|MEDIUM|LOW`, `reviewStatus: DRAFT|CONFIRMED`, `linkedTaskIds: string[]`, `version: number`, `createdAt`, `updatedAt`. Nullable: `sourceExcerpt: string|null`, `sourceDocRef: object|null`.
- Quyền: đọc theo `projects/{projectId}/members/{uid}`; chỉ `OWNER/LEADER` chốt `CONFIRMED` qua Supabase Edge.
- Concurrency & Idempotency: kiểm `expectedVersion` (`409 STALE_VERSION`); promotion sang task dùng `sha256(projectId + "|" + reqId + "|" + stableDraftId)` ngăn sinh trùng task khi retry; không cho AI tự phân công (`assigneeUid = null`).

### `12` Membership, Capacity Nullable & Dependency (`projects/{projectId}/members`, `tasks`, `assignmentHistory`)
- **Membership (Single Source of Truth):** `projects/{projectId}/members/{uid}`
  - Fields: `uid`, `role: OWNER|LEADER|MEMBER|REVIEWER`, `capacityHours: number | null` (**phân biệt 4 trạng thái**: `null → CAPACITY_UNKNOWN`, `<0/NaN → INVALID_CAPACITY`, `0 → NO_CAPACITY` / `NO_CAPACITY_OVERLOADED` nếu `rem > 0`, `>0 → OK/WARNING/OVERLOADED`), `windowStart: YYYY-MM-DD`, `windowEnd: YYYY-MM-DD`, `joinedAt`.
- `tasks/{taskId}`: `title`, `assigneeUid: string|null`, `estimatedHours: number|null`, `remainingHours: number (>=0)`, `dependsOnTaskIds[]` (DAG kiểm bằng Kahn), `sourceRequirementIds[]`, `dueAt: Timestamp|null`, `status`, `version`, `updatedAt`.
- `assignmentHistory/{id}`: `taskId`, `fromUid`, `toUid`, `actorUid`, `reason`, `at`.

### `13` Kanban, Submission Versions & Reviews (`submissions`, `reviews`)
- `status` enum hợp lệ: **`TODO | IN_PROGRESS | IN_REVIEW | CHANGES_REQUESTED | DONE`**. (**Không** có `"REOPENED_BY_LEADER"` hay `"OVERDUE"` làm trạng thái Kanban; mở lại từ `DONE` chuyển về `IN_PROGRESS` hoặc `CHANGES_REQUESTED` kèm `auditReason` bắt buộc; `isOverdue`/`isBlocked` là thuộc tính tính động.)
- `tasks/{taskId}/submissions/{subId}`: `version: number`, `fileRef: object|null`, `linkUrl: string|null`, `authorUid`, `createdAt` (bất biến sau tạo).
- `tasks/{taskId}/reviews/{reviewId}`: `submissionId`, `reviewerUid`, `decision: APPROVE|REQUEST_CHANGES`, `checklistSnapshot[]`, `comment`, `createdAt`.

### `14` Meeting & Opt-in Free/Busy (`projects/{projectId}/meetings`)
- Fields: `title`, `durationMinutes`, `candidateSlots[]`, `votes{}`, `confirmedSlot: object|null`, `meetingUrl: string|null (https://)`, `status: POLLING|CONFIRMED|CANCELLED`, `version`, `updatedAt`.
- Đọc free/busy từ TV1 qua `AvailabilityRepository`: `{ intervals[], complete: boolean, consented: boolean }`. **Chỉ coi là `AVAILABLE`/`UNAVAILABLE` khi `consented == true && complete == true`**; còn lại bắt buộc `UNKNOWN`.

### `15` Minutes, Decisions & `stableActionId` (`projects/{projectId}/minutes`, `decisions`, `actions`)
- `minutes/{minutesId}`: `meetingId`, `version: number`, `rawText`, `status: DRAFT|CONFIRMED`, `updatedAt`.
- `minutes/{minutesId}/decisions/{decisionId}`: `text`, `status: PROPOSED|CONFIRMED|IMPLEMENTED|UNIMPLEMENTED|SUPERSEDED`, `supersededByDecisionId: string|null`, `updatedAt`.
- `minutes/{minutesId}/actions/{actionId}`: **`stableActionId: string`** (bất biến qua các `minutesVersion`!), `title`, `ownerUid: string|null`, `dueAt: Timestamp|null`, `linkedTaskId: string|null`, `idempotencyKey = sha256(projectId + "|" + meetingId + "|" + stableActionId)`.

---

## 5. Phân hệ TV4 — Học vụ & Tốt nghiệp (`16–20`, AI chỉ PDF/ảnh tại `17`)

### `16` Courses, Attempts, Grading Policies & GPA Scenarios (`users/{uid}/...`)
- `semesters/{semesterId}` & `courses/{courseId}`: nguồn chuẩn dùng chung toàn app (TV1/2/3 đọc theo ID ổn định).
- `courseAttempts/{attemptId}`: `courseId`, `semesterId`, `components[]` (`score: number|null`, `weight`), `finalScore10: number|null`, `grade4: number|null`, `credits: number`, `countsInGpa: boolean`, `countsAsEarned: boolean`, `status: IN_PROGRESS|PASSED|FAILED`, `updatedAt`.
- `gpaScenarios/{scenarioId}`: tách hoàn toàn khỏi `courseAttempts` thật.
- `gradingPolicies/{policyId}`: `scaleTable[]`, `retakePolicy: BEST|LATEST`, `verifiedWithUniversity: boolean`.

### `17` Curriculum Versions (`users/{uid}/curricula/{curriculumId}/versions/{versionId}`)
- Fields: `major`, `cohort`, `versionNumber`, `sourceFileId: string|null`, `sourceType: CSV|PDF|IMAGE|MANUAL`, `retakePolicy`, `allowSplitCourseCredits: boolean (default false)`, `equivalences[]` (`{ equivalenceGroupId, courseCodes[] }`), `blocks[]` (`{ id, name, requiredCredits, strictCap, hasUnknownRule, eligibleCourseCodes[] }`), `items[]`, `confirmedAt`.
- Validation trước lưu: không trùng mã, tín chỉ `1..20`, **kiểm tra chu trình tiên quyết (Kahn)** nếu có `prereqCodes`.

### `18` Degree Audit Allocation (`users/{uid}/degreeAudits/{auditId}`)
- Required: `curriculumVersionId: string`, `algorithmVersion: "constrained-mrv-v2"`, `allocationStatus: OPTIMAL|HEURISTIC_FALLBACK_BOUNDED`, `maxExpandedStates: number (default 20000)`, `maxTimeMs: number (default 150)`, `allocationResult: map<courseCode, blockId | "UNMATCHED">`, `blockSummaries[]` (`blockId`, `earnedCredits`, `requiredCredits`, `status: PASSED|NOT_MET|UNKNOWN_RULE`), `unknownRules[]`, `computedAt`.
- Quyền & Validation: owner-only; chỉ đọc `courseAttempts` thật (cấm trộn `gpaScenarios`); môn chỉ thuộc 1 khối gán thẳng, seed bằng MRV-block greedy, chỉ backtrack môn giao đa khối. Nếu chạm trần `maxExpandedStates`/`maxTimeMs`, trả `HEURISTIC_FALLBACK_BOUNDED` và cho phép sinh viên chỉnh tay.
- Lifecycle: snapshot chỉ đọc theo `computedAt`; tính lại tạo snapshot mới khi điểm thật hoặc `CurriculumVersion` đổi.

### `19` Report Versions (`users/{uid}/reportVersions/{reportId}`)
- Required: `title: string`, `semesterRange: { fromSemesterId, toSemesterId }`, `includedSections: string[] (>=1)`, `includeSimulation: boolean (default false)`, `chartSelections: string[]`, `commentary: string (default "")`, `missingDataSnapshot[]`, `pageCount: number (>=1)`, `versionNumber: number`, `createdAt`.
- Quyền & Validation: owner-only; luôn gắn disclaimer không thay bảng điểm chính thức; nếu `includeSimulation == true` bắt buộc gắn nhãn `[MÔ PHỎNG]`.
- Concurrency & Lifecycle: mỗi lần lưu tạo `reportVersion` bất biến mới (không ghi đè bản đã xuất PDF); guard phân trang `splitOversizedBlockOrScale` khi khối đơn cao hơn 1 trang A4.

### `20` Conduct Terms & Evidence (`users/{uid}/conductTerms/{termId}/entries/{entryId}`)
- Term required: `rubricId: string`, `selfAssessedScore: number|null`, `officialScore: number|null`, `maxTotal: number (default 100)`, `version: number`, `updatedAt`. (Tách bạch điểm tự chấm và điểm chính thức.)
- Entry required: `criterionId: string`, `title: string`, `points: number (>=0, finite)`, `createdAt`, `updatedAt`. Nullable: `activityRefId: string|null`, `evidenceFileRef: object|null`, `capturedAt: Timestamp|null` (timestamp không phải xác thực chính thức).
- Quyền & Validation: owner-only; chặn điểm âm/NaN; chống cộng trùng theo `criterionId + "|" + (activityRefId ?? entryId)`; bytes ảnh nén `.webp` lưu tại Supabase private qua Edge (`uploadIntentKey`/`finalizeKey`).

---

## 6. Phân hệ TV5 — Nghề nghiệp & Phát triển (`21–25`, Rule-based, Không AI)

### `21` CV–JD Matching & Data Coverage (`users/{uid}/matchReports/{reportId}`)
- Fields: `cvVersionId`, `jdId`, `status: COMPUTED|INSUFFICIENT_DATA`, `score: number | null` (`null` khi `activeWeight == 0` hoặc `coverageRatio < minCoverage`), `applicableCount: number`, `evaluatedCount: number`, `coverageRatio: number (0..1)`, `missingRequiredCount: number`, `minCoverage: number (default 0.50)`, `matrix[]` (`{ skill, kind: REQUIRED|PREFERRED, status: VERIFIED_EVIDENCE|SELF_CLAIMED|NOT_FOUND_IN_CV|UNKNOWN_AMBIGUOUS|NOT_APPLICABLE, weight: number|null }`), `createdAt`.

### `22` Skill Roadmap (`users/{uid}/roadmaps/{roadmapId}/milestones/{mId}`)
- Roadmap required: `targetRole: string`, `stages[]`, `version: number`, `createdAt`, `updatedAt`. Nullable: `sourceMatchId: string|null`.
- Milestone required: `stageOrder: number (>=1)`, `skillId: string`, `deliverable: string`, `estimatedHours: number (>0)`, `dueDate: YYYY-MM-DD`, `dependsOnMilestoneIds: string[]`, `status: PLANNED|IN_PROGRESS|COMPLETED_UNVERIFIED|EVIDENCED`, `tv1SyncKey: "roadmap:{roadmapId}:{mId}"`, `updatedAt`. Nullable: `evidenceRef: string|null`.
- Quyền, Validation & Lifecycle: owner-only; kiểm tra chu trình bằng Kahn trên `dependsOnMilestoneIds[]` trước khi lưu; tick xong thiếu minh chứng giữ `COMPLETED_UNVERIFIED` (không tự nâng `VERIFIED_EVIDENCE` ở `21`); xóa milestone rút projection tương ứng ở TV1 theo `tv1SyncKey`.

### `23` Opportunity External Identity & Mapping (2 tầng)
- **Bảng ánh xạ nguồn:** `opportunitySourceMappings/{sourceKey}` (ID = `sha256(sourceNamespace + "|" + (externalId ? "id:"+externalId : "url:"+canonicalUrl))`; server write).
  - Fields: `sourceId`, `sourceNamespace`, `extKey`, `canonicalUrl`, `canonicalOpportunityId`, `firstSeenAt`, `lastSeenAt`.
- **Bản ghi chuẩn:** `opportunities/{canonicalOpportunityId}` (public read khi `approved == true`; server write).
  - Fields: `title`, `type`, `approved: boolean`, `sourceLinks[]` (`{ sourceId, url, lastCheckedAt }`), `currentDeadlineAt: Timestamp|null`, `deadlineHistory[]` (`{ from, to, at, sourceId }`), `status: ACTIVE|EXTENDED|EXPIRED|REMOVED|REOPENED`, `rules[]` (`{ field, op, threshold, verified: boolean }`), `lastCheckedAt`, `updatedAt`.
  - Bản nhập tay / Facebook: `users/{uid}/savedOpportunities/{id}` (owner-only).

### `24` Application Lifecycle & Internal Calendar Consent (`users/{uid}/applications/{appId}`)
- Fields: `opportunityId: string|null`, `roleTitle`, `status: PREPARING|SUBMITTED|INTERVIEW|OFFER|REJECTED|WITHDRAWN`, `pinnedCvVersionId: string|null`, `attachedCertIds[]`, `checklist[]`, `timeline[]`, `interviewAt: Timestamp|null`, **`internalCalendarSyncConsent: boolean (default false)`** (tách biệt hoàn toàn với quyền OS Android `READ_CALENDAR`), `syncConsentUpdatedAt: Timestamp|null`, `tv1EventKeyPrefix: "career:{appId}"`, `updatedAt`.

### `25` CV/Portfolio Draft Revision, Counter & Immutable Versions
- `users/{uid}/cvDrafts/{draftId}`: **`revision: number (default 1)`**, `targetRole`, `fields[]`, `projectItems[]`, `updatedAt`.
- `users/{uid}/cvCounters/{roleSlug}`: **`lastVersion: number`**, `updatedAt` (chỉ cập nhật trong Firestore transaction).
- `users/{uid}/cvOps/{requestId}`: `result: { versionId, versionNumber }`, `createdAt` (idempotency ledger).
- `users/{uid}/cvVersions/{versionId}` (**bất biến**): `targetRole`, `versionNumber`, `immutable: true`, `restoredFromVersionId: string|null`, `visibleFields[]` (mặc định `isPublic = false`), `pinnedTv3Refs[]` (`{ taskId, acceptedSubmissionId, personalContribution, role }`), `requestId`, `createdAt`.

---

## 7. Composite Indexes đề xuất (khi truy vấn thật triển khai)
| Collection | Fields | Mục đích |
|---|---|---|
| `users/{uid}/events` | `(type ASC, startAt ASC)` | Truy vấn lịch tuần/tháng & conflict window (`01`) |
| `users/{uid}/deadlines` | `(status ASC, dueAt ASC)` | Tính `cumulativeShortfall` chỉ cho `OPEN` (`02`) |
| `users/{uid}/documents` | `(courseId ASC, status ASC, updatedAt DESC)` | Lọc thư viện tài liệu theo môn (`06`) |
| `users/{uid}/notes` | `(status ASC, updatedAt DESC)` | Hàng đợi Cần làm rõ (`07`) |
| `projects/{pid}/tasks` | `(status ASC, dueAt ASC)` | Bảng Kanban & cờ quá hạn tính động (`12, 13`) |
| `opportunities` | `(approved ASC, status ASC, currentDeadlineAt ASC)` | Feed cơ hội còn hạn đã duyệt (`23`) |
