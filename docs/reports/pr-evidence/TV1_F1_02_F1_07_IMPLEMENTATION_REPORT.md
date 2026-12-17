# TV1 Implementation Report — F1.02 Timetable Management & F1.07 Schedule Conflict Detection

> Báo cáo chính thức được Git theo dõi (tracked) cho vertical slice P0 đầu tiên của TV1 – Võ Minh Khoa.
> Mọi kết quả dưới đây chỉ phản ánh đúng trạng thái đã thực thi trên candidate mã nguồn mới nhất `96f3b9e`; các mục chưa chạy giữ nguyên trạng thái `NOT RUN` / `NOT VERIFIED`.

---

## 1. Feature ID

- **F1.02** – Timetable Management (`P0`)
- **F1.07** – Schedule Conflict Detection (`P0`)
- **Màn hình nghiệp vụ:** `1.2 Timetable & OCR Import` (chỉ giao phần CRUD + phát hiện trùng lịch `P0`; **F1.03** OCR Import là `P1` và **không** nằm trong đợt này).
- **Ngoài phạm vi đợt này:** Không triển khai `F1.01` Dashboard, `F1.04` Academic Calendar, `F1.05` Deadline, `F1.11` Smart Reminder hoặc bất kỳ tính năng `P1`/`P2` nào (`F1.03`, `F1.06`, `F1.08`, `F1.09`, `F1.10`).

---

## 2. Baseline SHA

- **`origin/develop` / `develop`:** `e3d851e` (`e3d851e5ca760bc1ba96aecc0eeadda10d092576`)
- **Merge commit đồng bộ `origin/develop` vào nhánh làm việc:** `5a8d732`

---

## 3. Current HEAD

- **Candidate mã nguồn & build đã kiểm chứng (Phase D):** `96f3b9e` (`96f3b9eee2cc522c1b348aa9516c958f3ab3ae4d`)
- **HEAD hiện tại:** Commit đồng bộ tài liệu này (`docs(academic): sync timetable verification results`) nằm ngay sau `96f3b9e`, chỉ cập nhật 4 file trong `docs/reports/pr-evidence/` (`TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md`, `TV1_TIMETABLE_PR_BODY.md`, `index.html#tv1`, và `tv1/PR19_PRE_PUSH_REVIEW.md`); không thay đổi mã Android/Kotlin, Gradle hay Firestore Rules nên toàn bộ kết quả build, unit test (`113/113`, TV1 `63/63`) và lint (`0 errors`) của `96f3b9e` giữ nguyên hiệu lực. Kiểm tra tip commit thực tế bằng `git log -1`.

---

## 4. Branch

- **Nhánh:** `feature/tv1-timetable-conflict-p0`
- **Active worktree:** `D:\UniFlow\build\tv1-timetable-worktree`
- **Trạng thái remote & PR #19:** `origin/feature/tv1-timetable-conflict-p0` hiện ở `2a135ca` (PR [#19](https://github.com/MartialKingHcmus/UniFlow/pull/19) đang `OPEN`, `draft = false`, có `CHANGES_REQUESTED` từ `huynhan2807` tại `2a135ca`). Các commit `e160650`, `96f3b9e` và commit đồng bộ tài liệu mới đang ở local và **chưa push** để Tech Lead duyệt trước.
- **Repo gốc được giữ nguyên:** `D:\UniFlow` (nhánh `feature/tv1-academic` @ `d77bbf0`), `backup/tv1-academic-before-split-20261214` (`d77bbf0`), `develop` (`e3d851e`), `main` (`2bbe67f`) và `stash@{0}` đều không bị sửa đổi.

---

## 5. Commit history

| Thứ tự | Commit SHA | Thông điệp | Ghi chú |
|---|---|---|---|
| 1 (có sẵn) | `83ac1b4` | `feat(academic): integrate timetable and schedule conflict detection` | Vertical slice F1.02 + F1.07 ban đầu |
| 2 (có sẵn) | `5a8d732` | `Merge remote-tracking branch 'origin/develop' into feature/tv1-timetable-conflict-p0` | Đồng bộ `origin/develop = e3d851e` |
| 3 (bổ sung) | `fce5405` | `fix(academic): harden timetable conflict checks, date helpers and repository errors` | Củng cố `DetectScheduleConflict` & `FirestoreTimetableRepository` |
| 4 (bổ sung) | `fb717f5` | `feat(academic): add timetable day/week navigation, class details and conflict details` | UI `ALL`/`WEEK`/`DAY`, dialog chi tiết & cảnh báo trùng lịch |
| 5 (bổ sung) | `c60d5c2` | `test(academic): add timetable viewmodel, date helper and conflict edge-case tests` | Bổ sung 24 unit test (`TimetableTest`, `FirestoreClassSessionMapperTest`, `TimetableViewModelTest`) |
| 6 (bổ sung) | `8da9bee` | `docs(academic): record NOT VERIFIED timetable evidence status` | Ghi nhận trạng thái ban đầu tại `docs/reports/pr-evidence/index.html#tv1` |
| 7 (bổ sung) | `987a49e` | `docs(academic): add timetable verification report and draft PR body` | Tạo báo cáo 19 mục, PR body & cập nhật Phase B |
| 8 (bổ sung) | `dc5e831` | `docs(academic): clarify timetable draft PR verification limitations` | Bảng kết quả, hạn chế Emulator Vulkan/RAM, phân biệt smoke test & instrumentation |
| 9 (bổ sung) | `2a135ca` | `docs(academic): fix timetable PR verification instructions` | Chuẩn hóa `$repoRoot`, tách 2 terminal Firebase Emulator, kiểm tra `adb install` |
| 10 (sửa lỗi review) | `e160650` | `fix(academic): handle legacy-only timetable empty states` | Sửa lỗi Empty state khi chỉ có `LegacyClassInterval` (`ALL`/`WEEK`/`DAY`), thêm `legacyOccursOnWeekday` & `12` test trong `TimetableDisplayStateTest` |
| 11 (review & badge) | `96f3b9e` | `fix(academic): align timetable day counts with visible schedules` | Đồng bộ badge đếm tổng lịch `CLASS` + `LegacyClassInterval` trên 7 chip `WEEK`, thêm guard `isKnownTimezone` trong `legacyOccursOn`, ẩn legacy khi nhập ngày lỗi ở `DAY`, thêm `8` test (`20/20`) |
| 12 (tài liệu) | *(TIP hiện tại)* | `docs(academic): sync timetable verification results` | Đồng bộ toàn bộ 4 tài liệu + báo cáo Pre-push Review |

- Toàn bộ lịch sử commit trước đó (`83ac1b4`..`96f3b9e`) được giữ nguyên (không amend, rebase hoặc squash).

---

## 6. Implementation summary

### Danh sách file mã nguồn & tài liệu thuộc vertical slice
- **Domain (`feature/academic/domain/`):**
  - `android/app/src/main/java/vn/hcmus/uniflow/feature/academic/domain/model/ClassSession.kt`
  - `android/app/src/main/java/vn/hcmus/uniflow/feature/academic/domain/repository/TimetableRepository.kt`
  - `android/app/src/main/java/vn/hcmus/uniflow/feature/academic/domain/usecase/DetectScheduleConflict.kt`
- **Data (`feature/academic/data/`):**
  - `android/app/src/main/java/vn/hcmus/uniflow/feature/academic/data/mapper/FirestoreClassSessionMapper.kt`
  - `android/app/src/main/java/vn/hcmus/uniflow/feature/academic/data/repository/FirestoreTimetableRepository.kt`
- **UI & Navigation (`feature/academic/ui/`):**
  - `android/app/src/main/java/vn/hcmus/uniflow/feature/academic/ui/navigation/AcademicNavGraph.kt`
  - `android/app/src/main/java/vn/hcmus/uniflow/feature/academic/ui/timetable/TimetableViewModel.kt`
  - `android/app/src/main/java/vn/hcmus/uniflow/feature/academic/ui/timetable/TimetableScreen.kt`
- **Tests (`test/` & `androidTest/`):**
  - `android/app/src/test/java/vn/hcmus/uniflow/feature/academic/TimetableTest.kt`
  - `android/app/src/test/java/vn/hcmus/uniflow/feature/academic/FirestoreClassSessionMapperTest.kt`
  - `android/app/src/test/java/vn/hcmus/uniflow/feature/academic/TimetableViewModelTest.kt`
  - `android/app/src/test/java/vn/hcmus/uniflow/feature/academic/TimetableDisplayStateTest.kt`
  - `android/app/src/androidTest/java/vn/hcmus/uniflow/feature/academic/FirestoreTimetableInstrumentedTest.kt`
- **Minh chứng & tài liệu PR (`docs/reports/pr-evidence/`):**
  - `docs/reports/pr-evidence/index.html` (chỉ sửa `<section id="tv1">`)
  - `docs/reports/pr-evidence/TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md`
  - `docs/reports/pr-evidence/TV1_TIMETABLE_PR_BODY.md`
  - `docs/reports/pr-evidence/tv1/PR19_PRE_PUSH_REVIEW.md`
- **File dùng chung & module khác không đụng tới:** `core/`, `navigation/`, `MainActivity.kt`, `firebase/firestore.rules`, `firebase/tests/emulator-smoke.mjs`, `android/app/build.gradle.kts`, `android/gradle/libs.versions.toml`, `android/gradle.properties`, root `index.html`, và toàn bộ mã của TV2–TV5.

### Khắc phục lỗi Empty State & Badge đếm lịch theo review PR #19 (`e160650` & `96f3b9e`)
- **Root cause:** Trước đây `TimetableScreen.kt` lọc `visibleLegacy` ở **sau** khối `when (viewMode)`, còn cả 3 chế độ `ALL`/`WEEK`/`DAY` chỉ kiểm tra danh sách `CLASS` quản lý có rỗng hay không. Do đó khi không có `CLASS` mới nhưng vẫn còn `LegacyClassInterval` hợp lệ, UI vừa hiện thông báo trống vừa hiện mục `"Lịch cũ · chỉ xem"`. Ngoài ra, chế độ `ALL` chưa lọc legacy theo `filterWeekday`, chế độ `WEEK` tính `semesterClasses` 2 lần và badge 7 chip ngày chỉ đếm `CLASS` quản lý dù khi chạm chip nhảy sang `DAY` sẽ hiển thị cả legacy; đồng thời `DetectScheduleConflict.legacyOccursOn` chưa kiểm tra `isKnownTimezone(timezone)` và chế độ `DAY` vẫn giữ thẻ legacy nếu ô nhập ngày đang lỗi.
- **Cách khắc phục (`e160650` + `96f3b9e`):**
  1. Bổ sung `DetectScheduleConflict.legacyOccursOnWeekday(...)` (tôn trọng biên `endEpochMs - 1L`, duyệt tối đa 7 ngày, không suy diễn lặp tuần) và thêm `!isKnownTimezone(timezone)` vào `DetectScheduleConflict.legacyOccursOn(...)`.
  2. Tách `TimetableDisplayState` + `buildTimetableDisplayState(...)` trong `TimetableScreen.kt` và lưu qua `remember(state.timetable.classes, state.timetable.legacy, term, viewMode, anchorDate, filterWeekday)`: lọc trùng theo `distinctBy { it.id }`, loại bản ghi sai interval/timezone, lọc học kỳ, lọc theo chế độ `ALL`/`WEEK`/`DAY`, và chỉ tạo `emptyMessage` khi **cả `CLASS` lẫn `visibleLegacy` đều rỗng**.
  3. Tính sẵn `weekLegacyByDay` và `dayScheduleCount(day)` (tổng `CLASS` + `LegacyClassInterval` hợp lệ trong ngày) cho dải 7 chip ở `WEEK` để khớp đúng danh sách khi chuyển sang `DAY` (Trường hợp A); ẩn danh sách legacy khi đang có lỗi nhập ngày `dayDateInputInvalid` ở chế độ `DAY`.
  4. Bổ sung `20` regression unit test trong `TimetableDisplayStateTest.kt` (`12` test Empty state + filter trong `e160650` và `8` test badge count + timezone/midnight trong `96f3b9e`).

### Luồng dữ liệu chính (Data Flow)
1. `AcademicNavGraph` lắng nghe `FirebaseServices.authRepository.state`; khi ở `AuthState.SignedIn(uid, _)` sẽ tạo `TimetableViewModel` với key `"timetable:$uid"` trong `key(uid) { TimetableScreen(model) }`.
2. `TimetableViewModel` kết hợp `SemesterRepository.observeSemesters(uid)`, `CourseRepository.observeCourses(uid)` và `TimetableRepository.observe(uid)` thành `TimetableUiState` (`Loading`, `Ready`, `Error`).
3. `TimetableContent` gọi `buildTimetableDisplayState(...)` trong `remember(...)` để tính nhất quán danh sách `CLASS`, `visibleLegacy`, `weekClassesByDay`, `weekLegacyByDay` (`dayScheduleCount`) và `emptyMessage`.
4. Khi người dùng thao tác (Tạo / Sửa / Xóa), `TimetableScreen` gọi `validate`, `conflictWarning`, `save`, `delete` trên `TimetableViewModel`.
5. `FirestoreTimetableRepository` khóa `Mutex` trong tiến trình, xác nhận `auth.currentUid() == uid`, validate lại draft, truy vấn `Source.SERVER` các bản ghi `CLASS` mới nhất, kiểm tra xung đột với cả `classes` lẫn `legacy`, serialize qua `FirestoreClassSessionMapper.toData`, gắn `serverTimestamp()`, ghi lên Firestore và ánh xạ `FirebaseFirestoreException` thành thông báo lỗi dễ hiểu.
6. Snapshot listener (`MetadataChanges.INCLUDE`, bỏ qua `hasPendingWrites()`) phát `TimetableSnapshot` mới về `TimetableViewModel` và cập nhật `TimetableScreen`.

---

## 7. UI functionality

| # | Tương tác bắt buộc | Trạng thái trong mã nguồn (`96f3b9e`) | Kiểm chứng runtime |
|---|---|---|---|
| 1 | Mở Timetable từ Academic navigation | `AcademicNavGraph` (`ACADEMIC_ROUTE`) mount `TimetableScreen` theo `key(uid)` | `NOT VERIFIED` |
| 2 | Hiển thị thời khóa biểu & Empty state đúng với legacy | `TimetableScreen` + `buildTimetableDisplayState` xử lý Loading, Error (+ Thử lại), Empty (chỉ khi không có cả CLASS lẫn legacy hợp lệ), Ready, cache notice, `unreadableCount` và thẻ legacy chỉ xem | `NOT VERIFIED` |
| 3 | Chuyển theo tuần hoặc ngày | `TimetableViewMode` (`ALL` / `WEEK` / `DAY`) với `← Tuần trước` / `Tuần này` / `Tuần sau →`, dải 7 chip có tổng lịch `CLASS + Legacy`, và `← Trước` / `Hôm nay` / `Sau →` + ô nhảy ngày `yyyy-MM-dd` | `NOT VERIFIED` |
| 4 | Xem chi tiết lớp học | Bấm thẻ `ClassSessionCard` hoặc nút `"Chi tiết"` mở `ClassDetailDialog`, hoặc bấm thẻ legacy mở `LegacyDetailDialog` (chỉ xem) | `NOT VERIFIED` |
| 5 | Tạo ca học mới | Nút `"Thêm ca học"` → `SessionEditor` (tự điền ngày bắt đầu và thứ theo `anchorDate`) → `TimetableViewModel.save` → `FirestoreTimetableRepository.save` | `NOT VERIFIED` |
| 6 | Chỉnh sửa ca học | Nút `"Sửa"` trên thẻ hoặc trong `ClassDetailDialog` → `SessionEditor` nạp sẵn `editing` (loại trừ `editing.id` khỏi kiểm tra trùng lịch) | `NOT VERIFIED` |
| 7 | Xóa ca học | Nút `"Xóa"` trên thẻ hoặc dialog chi tiết → hộp thoại xác nhận `AlertDialog` (hiển thị môn, thứ, giờ, phòng) → `TimetableViewModel.delete` | `NOT VERIFIED` |
| 8 | Chọn môn học và học kỳ | `Selector("Học kỳ", ...)` và `Selector("Môn học", ...)` đọc từ `SemesterRepository` & `CourseRepository` (TV4) | `NOT VERIFIED` |
| 9 | Cấu hình lặp hằng tuần hoặc một lần | `Switch` `"Lặp hằng tuần"`; khi tắt sẽ ẩn `"Đến ngày"`, đặt `effectiveUntil = effectiveFrom` và tự đồng bộ `weekday` theo ngày `yyyy-MM-dd` đã chọn | `NOT VERIFIED` |
| 10 | Hiển thị lỗi validation | `DetectScheduleConflict.validate` + `TimetableViewModel.validate`; hiện lỗi inline khi bấm lưu (hoặc ngay khi đang sửa) và trim khoảng trắng trước khi lưu | `NOT VERIFIED` |
| 11 | Cảnh báo trùng lịch | `TimetableViewModel.conflictWarning` hiển thị `"Cảnh báo trùng lịch: Trùng lịch với N ca học đã lưu: ..."` và khóa nút Lưu khi đang trùng | `NOT VERIFIED` |
| 12 | Reload màn hình giữ dữ liệu đã lưu | Nút `"Làm mới"` (`viewModel::retry`) trên thanh công cụ + Firestore snapshot listener / đọc `Source.SERVER` trước khi ghi | `NOT VERIFIED` |

---

## 8. Firestore data contract

Tham chiếu hợp đồng dữ liệu: [events-and-deadlines.md](../../schema/events-and-deadlines.md) (§1–§2).

| Collection path | Mục đích | Quyền truy cập tại TV1 | Owner | Composite index |
|---|---|---|---|---|
| `users/{uid}/events/{eventId}` (`type == "CLASS"`) | Ca học lặp tuần & một lần (`temporalKind = "INTERVAL"`, `sourceType = "TIMETABLE"`, `sourceId = eventId`) | Read + Create + Update + Delete | TV1 | Không (`whereEqualTo("type", "CLASS")` là single-field) |
| `users/{uid}/semesters/{semesterId}` | Danh sách học kỳ để chọn và kiểm tra thuộc về | Read-only (`FirestoreSemesterRepository`) | TV4 | Không |
| `users/{uid}/courses/{courseId}` | Danh sách môn học và ánh xạ tên môn | Read-only (`FirestoreCourseRepository`) | TV4 | Không |

- **Các trường lưu của document `CLASS`:** `type` (`"CLASS"`), `title` (`"Lịch học"`), `startAt`, `endAt`, `timezone`, `temporalKind` (`"INTERVAL"`), `sourceType` (`"TIMETABLE"`), `sourceId`, `semesterId`, `courseId`, `weekday`, `startMinute`, `endMinute`, `room`, `effectiveFrom`, `effectiveUntil`, `repeatsWeekly`, `createdAt`, `updatedAt`.
- **Firestore Rules (`firebase/firestore.rules`):** `validEvent()` hiện kiểm tra `owner(uid)`, các khóa bắt buộc `['type', 'title', 'startAt', 'endAt', 'timezone']`, `type` hợp lệ (`CLASS` có trong enum), `title`/`timezone` không rỗng và `startAt < endAt`. `validClassEvent` từ nhánh cũ `feature/tv1-academic` **cố ý không gộp vào PR này** theo lộ trình A05 ([FOUNDATION_ROADMAP_A04_A05_A06.md](../../development/FOUNDATION_ROADMAP_A04_A05_A06.md)), vì việc siết chặt schema `CLASS` cần PR Rules riêng với test ALLOW/DENY đầy đủ và sẽ làm hỏng fixture 5 trường hiện có trong `FirestoreTimetableInstrumentedTest` và `firebase/tests/emulator-smoke.mjs` nếu không cập nhật đồng bộ.

---

## 9. UID ownership

- `AcademicNavGraph` chỉ tạo `TimetableViewModel` trong nhánh `AuthState.SignedIn`, dùng key `"timetable:$uid"` và `key(uid) { TimetableScreen(model) }`.
- `FirestoreTimetableRepository.requireOwner(uid)` xác minh `uid.isNotBlank() && auth.currentUid() == uid` trước khi observe và trước/sau khi đọc server ở `save`/`delete`.
- Snapshot listener tự đóng ngay nếu `auth.currentUid() != ownerUid`.
- `firebase/firestore.rules` giới hạn `/users/{uid}/events/{eventId}` chỉ cho `owner(uid)` (`signedIn() && request.auth.uid == uid`).
- Giữ ranh giới liên phân hệ: TV1 chỉ đọc `semesters`/`courses` từ `core/model` do TV4 sở hữu, không ghi đè hay nhân bản collection môn học.

---

## 10. Legacy compatibility

- `FirestoreClassSessionMapper` xử lý an toàn các bản ghi thiếu trường tùy chọn, có giá trị `null`, sai kiểu `weekday`, sai `sourceType`/`sourceId`/`temporalKind`, hoặc lệch `firstOccurrence`:
  - Nếu có cặp `startAt`/`endAt` + `timezone` hợp lệ và `end > start`, bản ghi chuyển thành `LegacyClassInterval` (hiển thị dạng thẻ **chỉ xem** trên UI, mở được `LegacyDetailDialog`).
  - Các document `CLASS` lỗi hoàn toàn (ví dụ `timezone` không hợp lệ hoặc `endAt <= startAt`) được đếm vào `unreadableCount` thay vì làm crash toàn bộ query/màn hình.
- **Lọc hiển thị & bảo toàn legacy trên UI (`buildTimetableDisplayState`):**
  - Chỉ hiển thị legacy hợp lệ (`endEpochMs > startEpochMs`, `isKnownTimezone(timezone)`), khử trùng theo `id`, lọc theo `semesterId` (`null` hoặc trùng học kỳ đang chọn) và theo chế độ `ALL` (`filterWeekday` qua `legacyOccursOnWeekday`) / `WEEK` (`legacyOccursOn` trong 7 ngày của tuần) / `DAY` (`legacyOccursOn` cho `anchorDate`).
  - Khi không có `CLASS` mới nhưng có legacy phù hợp bộ lọc, UI **hiển thị mục `"Lịch cũ · chỉ xem"` và không hiển thị thông báo trống**.
- **Đảm bảo không tự ý ghi đè bản ghi legacy:** Đọc danh sách từ Firestore chỉ map sang domain/UI, không trigger ghi ngược. Trong `FirestoreTimetableInstrumentedTest` (dòng 47–49, 82–84) đã thiết kế kiểm chứng `legacy` 5 trường giữ nguyên data trên server và không bị thêm `repeatsWeekly` (hiện test này chưa chạy — xem Mục 13).

---

## 11. Conflict Detection behavior

- `DetectScheduleConflict` hỗ trợ:
  - Ca học lặp hằng tuần (`repeatsWeekly = true`) và ca học một lần (`repeatsWeekly = false`, `effectiveUntil == effectiveFrom`).
  - Khoảng ngày hiệu lực `[effectiveFrom, effectiveUntil]` và ngày không có thứ khớp trong khoảng.
  - Xử lý timezone và instant (`firstOccurrence`, giới hạn biên `midnight` / cross-midnight TZ, kiểm tra biên `> 10` năm).
  - Ca học kề nhau (`09:30` kết thúc vs `09:30` bắt đầu) **không** bị báo trùng.
  - **Loại trừ self-conflict:** Khi sửa ca học (`editingId != null`), ca học có cùng `id` được loại trừ khỏi danh sách kiểm tra trùng.
  - **Kiểm tra trùng với bản ghi legacy:** `DetectScheduleConflict` đối chiếu cả danh sách `classes` lẫn `legacy` (`LegacyClassInterval`).
  - **Phạm vi học kỳ:** Kiểm tra xung đột trong cùng `semesterId` (cộng các bản ghi legacy có `semesterId == null`).
  - **Phản hồi UI & chốt chặn lưu:** `TimetableViewModel.conflictWarning` hiển thị tên môn/tiêu đề và khung giờ trùng; nút Lưu trên `SessionEditor` bị khóa khi có conflict; khi bấm lưu, `FirestoreTimetableRepository` khóa `Mutex` cục bộ và đọc `Source.SERVER` kiểm tra lại một lần nữa trước khi ghi.

---

## 12. Unit test results

**Trạng thái: `PASS` trên `96f3b9e`** (`BUILD SUCCESSFUL` trong `59s`, `exit=0`).

- **Môi trường & lệnh thực thi (PowerShell 5.1):**
  ```powershell
  $repoRoot = (git rev-parse --show-toplevel).Trim()
  $env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
  $env:ANDROID_HOME = 'E:\Android\Sdk'
  $env:GRADLE_OPTS = '-Xmx256m'
  $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
  Set-Location (Join-Path $repoRoot 'android')
  .\gradlew.bat testDebugUnitTest --no-daemon --no-configuration-cache --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' --console=plain
  Set-Location $repoRoot
  ```
- **Tổng hợp từ XML mới nhất (`android/app/build/test-results/testDebugUnitTest/TEST-*.xml`):** **113 tests, 113 passed, 0 failures, 0 errors, 0 skipped.**

| Suite | Số `@Test` | Pass | Fail / Skip | Ghi chú |
|---|---:|---:|---:|---|
| `feature.academic.TimetableTest` | 18 | 18 | 0 / 0 | CRUD validation, recurrence, timezone/midnight, `weekStartMonday`/`weekDays`/`occursInWeek`/`legacyOccursOn` |
| `feature.academic.FirestoreClassSessionMapperTest` | 12 | 12 | 0 / 0 | Mapping chuẩn, `LegacyClassInterval`, `unreadableCount`, trim `room` |
| `feature.academic.TimetableViewModelTest` | 13 | 13 | 0 / 0 | State flow, filter, validation, conflict warning, retry, error, delete (fake repos) |
| `feature.academic.TimetableDisplayStateTest` *(mới ở `e160650` + `96f3b9e`)* | 20 | 20 | 0 / 0 | `12` test Empty state & filter (`e160650`) + `8` test badge `dayScheduleCount`, timezone & biên nửa đêm (`96f3b9e`) |
| **Tổng riêng `feature/academic` (TV1)** | **63** | **63** | **0 / 0** | **100% pass** |
| `ExampleUnitTest` | 1 | 1 | 0 / 0 | Default app unit test |
| `feature.career` (4 suites: `4+5+3+2`) | 14 | 14 | 0 / 0 | Existing baseline tests |
| `feature.learning` (3 suites: `6+6+5`) | 17 | 17 | 0 / 0 | Existing baseline tests |
| `feature.performance` (6 suites: `3+2+5+5+1+2`) | 18 | 18 | 0 / 0 | Existing baseline tests |
| **Toàn dự án** | **113** | **113** | **0 / 0** | **Không có test nào bị bỏ qua** |

---

## 13. Instrumentation results

1. **Firebase Local Emulator Rules smoke (`demo-uniflow`):** **`PASS` (`10/10`)** *(đã chạy trước đó trên `8da9bee`; `firebase/firestore.rules` và `firebase/tests/emulator-smoke.mjs` không thay đổi tới `96f3b9e`)*.
   - Chỉ xác minh Rules cơ bản và cấu hình Emulator — **KHÔNG thay thế** `FirestoreTimetableInstrumentedTest`.
2. **`FirestoreTimetableInstrumentedTest` (`sdkCrudConflictAndLegacyCompatibility` — 1 `@Test`):** **`NOT RUN`**
   - Lý do: AVD `Medium_Phone` (`android-36/google_apis_playstore/x86_64`) yêu cầu `2,560 MB` RAM guest, driver Intel Iris Xe Vulkan (`1.2.190 < 1.3.240`) fallback Lavapipe/SwiftShader (`Failed to load opengl32sw`) và đã timeout `emulator-5554 offline` sau 180s khi virtual commit còn trống không đủ để chạy AVD + Emulator đồng thời.
3. **Firebase Cloud:** **`NOT TESTED`** (không deploy Rules/Functions và không chạy kiểm thử trên project Cloud; mọi kiểm thử đều nhắm vào `demo-uniflow` Emulator cục bộ).
4. **Lưu ý lịch sử:** Các ảnh/kết quả kiểm thử cũ ngày `03/12/2026` thuộc nhánh `feature/tv1-academic` (`d77bbf0`) **không** được tính là minh chứng cho candidate hiện tại.

---

## 14. Build results

- **`assembleDebug`:** **`PASS`** (`BUILD SUCCESSFUL` trong `37s` khi chạy cùng `assembleDebugAndroidTest`, `exit=0` trên `96f3b9e`).
  - Artifact: `android/app/build/outputs/apk/debug/app-debug.apk` — **`23,093,076` bytes** (`2026-12-17 16:16:59`).
- **`assembleDebugAndroidTest`:** **`PASS`** (trên `96f3b9e`).
  - Artifact: `android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` — **`608,471` bytes** (`2026-12-17 06:53:41`).
- **Cấu hình môi trường & file cục bộ (không commit):**
  - `android/local.properties` (gitignored, UTF-8 no BOM, LF): `sdk.dir=E\:/Android/Sdk`.
  - Có `android/app/src/debug/google-services.json` (gitignored).
  - Nguyên nhân lỗi JVM trước đây trong `android/hs_err_pid30008.log` (vẫn giữ nguyên untracked): `K2JVMCompiler` gặp `Native memory allocation (malloc) failed to allocate 4434584 bytes` khi `AvailPageFile` của Windows tụt xuống `5M` (`FreePhysicalMemory 472M`); build thành công sau khi dùng Android Studio JBR `25.0.3` với `--no-daemon --no-configuration-cache --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process'`.

---

## 15. Lint results

**Trạng thái: `PASS`** (`BUILD SUCCESSFUL` trong `1m 44s`, `exit=0` trên `96f3b9e`).

- Kết quả đọc từ `android/app/build/reports/lint-results-debug.txt`: **0 errors, 11 warnings, 2 hints** (không suppress bất kỳ warning nào).

| Phân loại | Số lượng | Chi tiết |
|---|---:|---|
| Error | 0 | Không có lỗi |
| Warning mới của TV1 | 0 | Mã nguồn `feature/academic` (gồm `e160650` và `96f3b9e`) không phát sinh warning mới |
| Hint của TV1 (có sẵn) | 2 | `AutoboxingStateCreation` (`mutableStateOf` → `mutableIntStateOf`) tại `TimetableScreen.kt:221` (`filterWeekday`) và `TimetableScreen.kt:694` (`weekday`) |
| Warning có sẵn ngoài TV1 | 11 | **6** trong `android/gradle/libs.versions.toml` (`AndroidGradlePluginVersion` agp `9.4.1→9.5.3`; `GradleDependency` coreKtx `1.19.1→1.20.0`, composeBom `2026.09.00→2026.12.00`, lifecycle `2.9.4→2.11.1`, firebaseBom `34.19.0→35.3.0`; `NewerVersionAvailable` kotlin `2.2.10→2.5.0`); **4** `ModifierParameter` trong `feature/career` (`CareerRoadmapP1Screen.kt:35`, `CareerStateComponents.kt:27, 50, 121`); **1** `StaticFieldLeak` tại `core/firebase/FirebaseServices.kt:29` |

---

## 16. UI evidence links

- **Trạng thái hiện tại:** **`NOT VERIFIED`** (`0/8` ảnh chụp màn hình).
- **Trang minh chứng chung:** [index.html#tv1](index.html#tv1)
- **Nội dung PR đã chuẩn bị:** [TV1_TIMETABLE_PR_BODY.md](TV1_TIMETABLE_PR_BODY.md)
- **Báo cáo Pre-push Review PR #19:** [tv1/PR19_PRE_PUSH_REVIEW.md](tv1/PR19_PRE_PUSH_REVIEW.md)
- **Hướng dẫn quy chuẩn minh chứng:** [PR_UI_EVIDENCE.md](../../development/PR_UI_EVIDENCE.md)

### Danh sách 8 ảnh cần chụp vào `docs/reports/pr-evidence/images/tv1/`
1. `images/tv1/f102-main.png` — Màn hình chính Timetable (`ALL`, đọc học kỳ/môn học seed từ TV4).
2. `images/tv1/f102-week-view.png` — Chế độ xem theo tuần (`Theo tuần`, dải 7 ngày có badge tổng lịch & điều hướng tuần).
3. `images/tv1/f102-day-view.png` — Chế độ xem theo ngày (`Theo ngày`, điều hướng ngày & nhập `yyyy-MM-dd`).
4. `images/tv1/f102-create-form.png` — Form tạo ca học & lỗi validation inline khi nhập thiếu/sai.
5. `images/tv1/f102-create-success.png` — Ca học tạo mới được lưu, hiện banner `"Đã lưu ca học"` (và kiểm tra persistence sau khi mở lại app).
6. `images/tv1/f102-class-detail.png` — Hộp thoại chi tiết ca học (`ClassDetailDialog`) / kết quả chỉnh sửa không tự báo conflict.
7. `images/tv1/f107-conflict-warning.png` — Cảnh báo trùng lịch (tên môn + khung giờ xung đột, nút Lưu bị khóa).
8. `images/tv1/f102-legacy-detail.png` — Bản ghi legacy chỉ xem (`LegacyDetailDialog`, không hiện Empty state song song khi chỉ có legacy) + xác nhận không crash khi có bản ghi malformed/unreadable.

---

## 17. Known limitations

1. **Giới hạn đồng bộ đa thiết bị (`Mutex` cục bộ):** `FirestoreTimetableRepository.save` dùng `Mutex` trong tiến trình + đọc `Source.SERVER` trước khi ghi, giúp chặn race condition trên cùng thiết bị nhưng **không** ngăn tuyệt đối concurrent writes từ hai thiết bị khác nhau nếu chưa có server-side transaction hoặc Cloud Function.
2. **Kiểm tra trùng lịch theo học kỳ:** `DetectScheduleConflict.conflicts` chỉ đối chiếu trong cùng `semesterId` (và bản ghi legacy có `semesterId == null`). Nếu hai học kỳ có ngày hiệu lực chồng lên nhau thì ca học khác `semesterId` chưa bị gắn cờ (cần Tech Lead chốt nghiệp vụ nếu muốn chặn xuyên học kỳ).
3. **Trường `title` lưu cứng `"Lịch học"`:** `FirestoreClassSessionMapper.toData` lưu `"title": "Lịch học"` và UI suy ra tên môn động từ `CourseRepository`; tránh lỗi stale title khi đổi tên môn, nhưng các trình đọc event thuần ngoài Timetable sẽ chỉ thấy `"Lịch học"` nếu không tự join `courseId`.
4. **Độ nghiêm ngặt của `FirestoreAcademicReferences`:** `FirestoreCourseRepository` và `FirestoreSemesterRepository` dùng `requireNotNull` cho `semesterId`/`courseName`/`label`; nếu document do TV4 tạo bị thiếu các trường này, flow kết hợp trên `TimetableViewModel` sẽ chuyển sang trạng thái `Error`.
5. **Artifact cục bộ untracked có sẵn:** `android/.kotlin/`, `android/hs_err_pid30008.log`, `android/replay_pid30008.log`, `how e160650` (cùng `android/local.properties`, `android/app/src/debug/google-services.json`, `build/`) còn nằm trong worktree; tuyệt đối không commit.
6. **Chưa chạy Emulator / máy thật:** `FirebaseServices.kt:20` hardcode `ANDROID_EMULATOR_HOST = "10.0.2.2"` nên máy thật qua USB không kết nối được Firebase Emulator cục bộ; cần Android Emulator `Medium_Phone` với `>= 5–6 GB` virtual commit trống để chạy Phase C–E.

---

## 18. A04/A05/A06 dependencies

Theo phân công hiện hành tại [TEAM_OWNERSHIP.md](../../development/TEAM_OWNERSHIP.md) (TV1 – Khoa `academic`, TV2 – An `learning`, TV3 – Nam `project`, TV4 – Hoàng `performance`, TV5 – Đạt `career`) và [FOUNDATION_ROADMAP_A04_A05_A06.md](../../development/FOUNDATION_ROADMAP_A04_A05_A06.md):

- **A04 (Auth & Session — TV1/Tech Lead):** `MainActivity.kt` chưa reset navigation state / back stack của `RootNavGraph` khi đổi UID; `FirestoreCourseRepository`/`FirestoreSemesterRepository` chưa re-check `auth.currentUid()`; bộ test phiên `S-01`..`S-10` vẫn đang mở ([SESSION_ARCHITECTURE.md](../../architecture/SESSION_ARCHITECTURE.md)).
- **A05 (Security & Rules — TV1/Tech Lead):** Cần một PR Rules riêng để đưa `validClassEvent` vào `firebase/firestore.rules` kèm test ALLOW/DENY và cập nhật đồng bộ fixture test.
- **A06 (Data Contracts — Tech Lead + TV1–TV5, [CONTRACT_MATRIX.md](../../development/CONTRACT_MATRIX.md)):**
  - `CourseRef` / `SemesterRef` bổ sung (`courseCode`, `credits`, `startDate`, `endDate`, `timezone`) thuộc sở hữu TV4.
  - `AvailabilityRepository` thực tế (cho TV3 Smart Meeting Scheduler, kèm consent & trạng thái `UNKNOWN`).
  - `LinkedEventRepository` từ TV5/TV3 phục vụ `F1.04` Calendar (Phase 3).
  - Contract `Deadline` (`users/{uid}/deadlines/{deadlineId}`) cho `F1.05` (Phase 2).
- **TV4 Firestore CRUD:** Luồng người dùng thực tế đọc học kỳ và môn học từ `users/{uid}/semesters` và `users/{uid}/courses`; hiện kiểm thử cục bộ cần TV4 hoàn thiện CRUD hoặc seed bằng `emulator-smoke.mjs --seed`.
- **Ghi chú tài liệu:** `UniFlow_Project_Scope_and_Development_Guide_v3.1.md` hiện có ở cả thư mục gốc và `docs/`; mô tả `CLASS` event hiện nằm tại [events-and-deadlines.md](../../schema/events-and-deadlines.md); báo cáo nháp trước đó tại `build/tv1-p0/phase-01-timetable/IMPLEMENTATION_REPORT.md` bị `.gitignore` bỏ qua và được thay thế chính thức bởi file này.

---

## 19. PR readiness assessment

**Trạng thái hiện tại:**
- **Về mặt Pre-push (cập nhật mã & tài liệu lên nhánh PR #19):** **`READY FOR PUSH`** — mã sửa review (`e160650` + `96f3b9e`), 4 tài liệu đồng bộ, `testDebugUnitTest` (`113/113`, TV1 `63/63`), `lintDebug` (`0 errors`), `assembleDebug`, `assembleDebugAndroidTest` và `verify_site.py` đều **PASS**.
- **Về mặt Merge PR #19 vào `develop`:** **`DRAFT / CHƯA ĐỦ ĐIỀU KIỆN MERGE`** cho đến khi:
  1. Push các commit mới lên `origin/feature/tv1-timetable-conflict-p0`, cập nhật mô tả PR #19 từ [TV1_TIMETABLE_PR_BODY.md](TV1_TIMETABLE_PR_BODY.md) (và chuyển Draft nếu chưa hoàn thành bước runtime).
  2. Chạy thành công `FirestoreTimetableInstrumentedTest` trên Emulator `demo-uniflow`.
  3. Kiểm chứng đủ 12 tương tác UI, legacy-only Empty state thực tế, không ghi đè legacy, cách ly tài khoản `a@abc.cc` / `b@abc.cc` và chụp đủ 8 ảnh PNG vào `docs/reports/pr-evidence/images/tv1/` cập nhật vào [index.html#tv1](index.html#tv1).
  4. Được `huynhan2807` review lại và chấp thuận sau khi bổ sung minh chứng.
