# TV1 Implementation Report — F1.02 Timetable Management & F1.07 Schedule Conflict Detection

> Báo cáo chính thức được Git theo dõi (tracked) cho vertical slice P0 đầu tiên của TV1 – Võ Minh Khoa.
> Mọi kết quả dưới đây chỉ phản ánh đúng trạng thái đã thực thi trên candidate `8da9bee`; các mục chưa chạy giữ nguyên trạng thái `NOT RUN` / `NOT VERIFIED`.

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

- **Candidate mã nguồn & build đã kiểm chứng (Phase A + B):** `8da9bee` (`8da9bee0f7161c75576322b871980d96b01745e7`)
- **HEAD hiện tại:** Commit tài liệu/báo cáo này nằm ngay sau `8da9bee`, chỉ thay đổi 3 file trong `docs/reports/pr-evidence/` (`index.html` mục `#tv1`, báo cáo này và PR body); không sửa mã nguồn Android/Kotlin, Gradle hay Firebase Rules nên kết quả biên dịch, unit test và lint của `8da9bee` giữ nguyên hiệu lực. Kiểm tra tip commit thực tế bằng `git log -1`.

---

## 4. Branch

- **Nhánh:** `feature/tv1-timetable-conflict-p0`
- **Active worktree:** `D:\UniFlow\build\tv1-timetable-worktree`
- **Lưu ý upstream:** Nhánh hiện track `origin/develop`. Khi được Tech Lead cho phép push, phải dùng `git push -u origin feature/tv1-timetable-conflict-p0` (không chạy `git push` trần).
- **Repo gốc được giữ nguyên:** `D:\UniFlow` (nhánh `feature/tv1-academic` @ `d77bbf0`), `backup/tv1-academic-before-split-20261214` (`d77bbf0`), `develop` (`e3d851e`), `main` (`2bbe67f`) và `stash@{0}` đều không bị sửa đổi.

---

## 5. Commit history

| Thứ tự | Commit SHA | Thông điệp | Ghi chú |
|---|---|---|---|
| 1 (có sẵn) | `83ac1b4` | `feat(academic): integrate timetable and schedule conflict detection` | Vertical slice F1.02 + F1.07 ban đầu |
| 2 (có sẵn) | `5a8d732` | `Merge remote-tracking branch 'origin/develop' into feature/tv1-timetable-conflict-p0` | Đồng bộ `origin/develop = e3d851e` |
| 3 (bổ sung) | `fce5405` | `fix(academic): harden timetable conflict checks, date helpers and repository errors` | Củng cố `DetectScheduleConflict` & `FirestoreTimetableRepository` |
| 4 (bổ sung) | `fb717f5` | `feat(academic): add timetable day/week navigation, class details and conflict details` | Hoàn thiện UI `ALL`/`WEEK`/`DAY`, dialog chi tiết & cảnh báo trùng lịch |
| 5 (bổ sung) | `c60d5c2` | `test(academic): add timetable viewmodel, date helper and conflict edge-case tests` | Bổ sung 24 unit test (`TimetableTest`, `FirestoreClassSessionMapperTest`, `TimetableViewModelTest`) |
| 6 (bổ sung) | `8da9bee` | `docs(academic): record NOT VERIFIED timetable evidence status` | Cập nhật trạng thái ban đầu tại `docs/reports/pr-evidence/index.html#tv1` |
| 7 (tài liệu) | *(TIP hiện tại)* | `docs(academic): add timetable verification report and draft PR body` | Báo cáo 19 mục, PR body & cập nhật Phase B tại `index.html#tv1` |

- Toàn bộ lịch sử commit trước đó (`83ac1b4`..`8da9bee`) được giữ nguyên (không amend, rebase hoặc squash).
- Thống kê thay đổi của candidate `8da9bee`:
  - `e3d851e..8da9bee`: 13 files changed, `+2261 / -3`.
  - `5a8d732..8da9bee`: 8 files changed, `+1252 / -113`.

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
  - `android/app/src/androidTest/java/vn/hcmus/uniflow/feature/academic/FirestoreTimetableInstrumentedTest.kt`
- **Minh chứng & tài liệu PR (`docs/reports/pr-evidence/`):**
  - `docs/reports/pr-evidence/index.html` (chỉ sửa `<section id="tv1">`)
  - `docs/reports/pr-evidence/TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md`
  - `docs/reports/pr-evidence/TV1_TIMETABLE_PR_BODY.md`
- **File dùng chung & module khác không đụng tới:** `core/`, `navigation/`, `MainActivity.kt`, `firebase/firestore.rules`, `firebase/tests/emulator-smoke.mjs`, `android/app/build.gradle.kts`, `android/gradle/libs.versions.toml`, `android/gradle.properties`, và toàn bộ mã của TV2–TV5.

### Luồng dữ liệu chính (Data Flow)
1. `AcademicNavGraph` lắng nghe `FirebaseServices.authRepository.state`; khi ở `AuthState.SignedIn(uid, _)` sẽ tạo `TimetableViewModel` với key `"timetable:$uid"` trong `key(uid) { TimetableScreen(model) }`.
2. `TimetableViewModel` kết hợp `SemesterRepository.observeSemesters(uid)`, `CourseRepository.observeCourses(uid)` và `TimetableRepository.observe(uid)` thành `TimetableUiState` (`Loading`, `Ready`, `Error`).
3. Khi người dùng thao tác (Tạo / Sửa / Xóa), `TimetableScreen` gọi `validate`, `conflictWarning`, `save`, `delete` trên `TimetableViewModel`.
4. `TimetableViewModel.save` trim input, kiểm tra hợp lệ học kỳ/môn học và trùng lịch qua `DetectScheduleConflict`, rồi gọi `FirestoreTimetableRepository.save(uid, normalized, editingId)`.
5. `FirestoreTimetableRepository` khóa `Mutex` trong tiến trình, xác nhận `auth.currentUid() == uid`, validate lại draft, truy vấn `Source.SERVER` các bản ghi `CLASS` mới nhất, kiểm tra xung đột với cả `classes` lẫn `legacy`, serialize qua `FirestoreClassSessionMapper.toData`, gắn `serverTimestamp()`, ghi lên Firestore và ánh xạ `FirebaseFirestoreException` thành thông báo lỗi dễ hiểu.
6. Snapshot listener (`MetadataChanges.INCLUDE`, bỏ qua `hasPendingWrites()`) phát `TimetableSnapshot` mới về `TimetableViewModel` và cập nhật `TimetableScreen`.

---

## 7. UI functionality

| # | Tương tác bắt buộc | Trạng thái trong mã nguồn (`8da9bee`) | Kiểm chứng runtime |
|---|---|---|---|
| 1 | Mở Timetable từ Academic navigation | `AcademicNavGraph` (`ACADEMIC_ROUTE`) mount `TimetableScreen` theo `key(uid)` | `NOT VERIFIED` |
| 2 | Hiển thị thời khóa biểu | `TimetableScreen` hỗ trợ Loading, Error (+ Thử lại), Empty, Ready, cảnh báo cache, `unreadableCount` và thẻ legacy chỉ xem | `NOT VERIFIED` |
| 3 | Chuyển theo tuần hoặc ngày | `TimetableViewMode` (`ALL` / `WEEK` / `DAY`) với `← Tuần trước` / `Tuần này` / `Tuần sau →`, dải 7 ngày bấm được, và `← Trước` / `Hôm nay` / `Sau →` + ô nhảy ngày `yyyy-MM-dd` | `NOT VERIFIED` |
| 4 | Xem chi tiết lớp học | Bấm thẻ `ClassSessionCard` hoặc nút `"Chi tiết"` mở `ClassDetailDialog` (môn, học kỳ, thứ, giờ + thời lượng, phòng, lặp/một lần, khoảng hiệu lực, timezone, doc ID, source) hoặc `LegacyDetailDialog` | `NOT VERIFIED` |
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
  - Nếu có cặp `startAt`/`endAt` + `timezone` hợp lệ và không âm/đảo ngược, bản ghi chuyển thành `LegacyClassInterval` (hiển thị dạng thẻ **chỉ xem** trên UI, mở được `LegacyDetailDialog`).
  - Các document `CLASS` lỗi hoàn toàn (ví dụ `timezone` không hợp lệ hoặc `endAt <= startAt`) được đếm vào `unreadableCount` thay vì làm crash toàn bộ query/màn hình.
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

**Trạng thái: `PASS` trên `8da9bee`** (`BUILD SUCCESSFUL` trong `1m 13s`, `exit=0`).

- **Môi trường & lệnh thực thi (PowerShell 5.1):**
  ```powershell
  $env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
  $env:ANDROID_HOME = 'E:\Android\Sdk'
  $env:GRADLE_OPTS = '-Xmx256m'
  $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
  Set-Location 'D:\UniFlow\build\tv1-timetable-worktree\android'
  .\gradlew.bat testDebugUnitTest --no-daemon --no-configuration-cache --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' --console=plain
  ```
- **Tổng hợp từ XML (`android/app/build/test-results/testDebugUnitTest/TEST-*.xml`):** **93 tests, 93 passed, 0 failures, 0 errors, 0 skipped.**

| Suite | Số `@Test` | Pass | Fail / Skip | Ghi chú |
|---|---:|---:|---:|---|
| `feature.academic.TimetableTest` | 18 | 18 | 0 / 0 | CRUD validation, recurrence, timezone/midnight, `weekStartMonday`/`weekDays`/`occursInWeek`/`legacyOccursOn` |
| `feature.academic.FirestoreClassSessionMapperTest` | 12 | 12 | 0 / 0 | Mapping chuẩn, `LegacyClassInterval`, `unreadableCount`, trim `room` |
| `feature.academic.TimetableViewModelTest` | 13 | 13 | 0 / 0 | State flow, filter, validation, conflict warning, retry, error, delete (fake repos) |
| **Tổng riêng `feature/academic` (TV1)** | **43** | **43** | **0 / 0** | **100% pass** |
| `ExampleUnitTest` | 1 | 1 | 0 / 0 | Default app unit test |
| `feature.career` (4 suites: `4+5+3+2`) | 14 | 14 | 0 / 0 | Existing baseline tests |
| `feature.learning` (3 suites: `6+6+5`) | 17 | 17 | 0 / 0 | Existing baseline tests |
| `feature.performance` (6 suites: `3+2+5+5+1+2`) | 18 | 18 | 0 / 0 | Existing baseline tests |
| **Toàn dự án** | **93** | **93** | **0 / 0** | **Không có test nào bị bỏ qua** |

---

## 13. Instrumentation results

1. **Firebase Local Emulator Rules smoke (`demo-uniflow`):** **`PASS` (`10/10`)**
   - Khởi động Auth + Firestore Emulator cục bộ bằng OpenJDK `21.0.11` (`JAVA_TOOL_OPTIONS='-Xmx384m -XX:MaxMetaspaceSize=192m'`).
   - `node firebase/tests/emulator-smoke.mjs` → `Firestore Rules: 10 checks passed on demo-uniflow Emulator.`
   - `node firebase/tests/emulator-smoke.mjs --seed` → `PASS` (seed `a@abc.cc`, `b@abc.cc`, `c@abc.cc`, `demo-semester`, `demo-course-1`). Emulator đã được tắt sạch sau khi chạy.
2. **`FirestoreTimetableInstrumentedTest` (`sdkCrudConflictAndLegacyCompatibility` — 1 `@Test`):** **`NOT RUN`**
   - Lý do: AVD `Medium_Phone` (`android-36/google_apis_playstore/x86_64`) tự ép `2,560 MB` RAM guest, fallback Lavapipe/SwiftShader (`Failed to load opengl32sw`) và đã timeout `emulator-5554 offline` sau 180s. Trong các lần kiểm tra sau đó, máy chủ chỉ còn `2.23–2.57 GB` virtual commit trống (`1.51–1.72 GB` RAM trống) và `adb devices` trống, không đủ vùng nhớ an toàn để chạy AVD + Emulator đồng thời.
3. **Firebase Cloud:** **`NOT TESTED`** (không deploy Rules/Functions và không chạy kiểm thử trên project Cloud; mọi kiểm thử đều nhắm vào `demo-uniflow` Emulator cục bộ theo quy định).
4. **Lưu ý lịch sử:** Các ảnh/kết quả kiểm thử cũ ngày `03/12/2026` thuộc nhánh `feature/tv1-academic` (`d77bbf0`) **không** được tính là minh chứng cho candidate hiện tại.

---

## 14. Build results

- **`assembleDebug`:** **`PASS`** (`BUILD SUCCESSFUL` trong `34s`, `exit=0` trên `8da9bee`).
  - Artifact: `android/app/build/outputs/apk/debug/app-debug.apk` — **`22,958,841` bytes** (build `2026-12-17 10:30:52`).
- **`assembleDebugAndroidTest`:** **`PASS`** (`BUILD SUCCESSFUL` trong `25s`, `exit=0` trên `8da9bee`).
  - Artifact: `android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` — **`608,471` bytes** (build `2026-12-17 06:53:41`).
- **Cấu hình môi trường & file cục bộ (không commit):**
  - Đã khôi phục `android/local.properties` (gitignored, UTF-8 no BOM, LF) thành `sdk.dir=E\:/Android/Sdk`.
  - Xác nhận có `android/app/src/debug/google-services.json` (gitignored).
  - Nguyên nhân lỗi JVM trước đây trong `android/hs_err_pid30008.log` (vẫn giữ nguyên untracked): `K2JVMCompiler` gặp `Native memory allocation (malloc) failed to allocate 4434584 bytes` khi `AvailPageFile` của Windows tụt xuống `5M` (`FreePhysicalMemory 472M`); build thành công sau khi dùng Android Studio JBR `25.0.3` với `--no-daemon --no-configuration-cache --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process'`.

---

## 15. Lint results

**Trạng thái: `PASS`** (`BUILD SUCCESSFUL` trong `1m 37s`, `exit=0` trên `8da9bee` sau khi escape dấu `:` trong `android/local.properties` và xóa cache lint cũ).

- Kết quả đọc từ `android/app/build/reports/lint-results-debug.txt` / `.sarif`: **0 errors, 11 warnings, 2 hints** (không suppress bất kỳ warning nào).

| Phân loại | Số lượng | Chi tiết |
|---|---:|---|
| Error | 0 | Không có lỗi (`PropertyEscape` đã được xử lý ở `android/local.properties`) |
| Warning mới của TV1 | 0 | Mã nguồn `feature/academic` không phát sinh warning mới |
| Hint của TV1 | 2 | `AutoboxingStateCreation` (`mutableStateOf` → `mutableIntStateOf`) tại `TimetableScreen.kt:97` (`filterWeekday`) và `TimetableScreen.kt:582` (`weekday`) |
| Warning có sẵn ngoài TV1 | 11 | **6** trong `android/gradle/libs.versions.toml` (`AndroidGradlePluginVersion` agp `9.4.1→9.5.3`; `GradleDependency` coreKtx `1.19.1→1.20.0`, composeBom `2026.09.00→2026.12.00`, lifecycle `2.9.4→2.11.1`, firebaseBom `34.19.0→35.3.0`; `NewerVersionAvailable` kotlin `2.2.10→2.5.0`); **4** `ModifierParameter` trong `feature/career` (`CareerRoadmapP1Screen.kt:35`, `CareerStateComponents.kt:27, 50, 121`); **1** `StaticFieldLeak` tại `core/firebase/FirebaseServices.kt:29` |

---

## 16. UI evidence links

- **Trạng thái hiện tại:** **`NOT VERIFIED`** (`0/8` ảnh chụp màn hình).
- **Trang minh chứng chung:** [index.html#tv1](index.html#tv1)
- **Nội dung PR đã chuẩn bị:** [TV1_TIMETABLE_PR_BODY.md](TV1_TIMETABLE_PR_BODY.md)
- **Hướng dẫn quy chuẩn minh chứng:** [PR_UI_EVIDENCE.md](../../development/PR_UI_EVIDENCE.md)

### Danh sách 8 ảnh cần chụp vào `docs/reports/pr-evidence/images/tv1/`
*(Thống nhất theo Phase E của task nghiệm thu; điều chỉnh lại danh sách nháp ban đầu ở `8da9bee` để khớp 8 tình huống ưu tiên:)*

1. `images/tv1/f102-main.png` — Màn hình chính Timetable (`ALL`, đọc học kỳ/môn học seed từ TV4).
2. `images/tv1/f102-week-view.png` — Chế độ xem theo tuần (`Theo tuần`, dải 7 ngày & điều hướng tuần).
3. `images/tv1/f102-day-view.png` — Chế độ xem theo ngày (`Theo ngày`, điều hướng ngày & nhập `yyyy-MM-dd`).
4. `images/tv1/f102-create-form.png` — Form tạo ca học & lỗi validation inline khi nhập thiếu/sai.
5. `images/tv1/f102-create-success.png` — Ca học tạo mới được lưu, hiện banner `"Đã lưu ca học"` (và kiểm tra persistence sau khi mở lại app).
6. `images/tv1/f102-class-detail.png` — Hộp thoại chi tiết ca học (`ClassDetailDialog`) / kết quả chỉnh sửa không tự báo conflict.
7. `images/tv1/f107-conflict-warning.png` — Cảnh báo trùng lịch (tên môn + khung giờ xung đột, nút Lưu bị khóa).
8. `images/tv1/f102-legacy-detail.png` — Bản ghi legacy chỉ xem (`LegacyDetailDialog`) + xác nhận không crash khi có bản ghi malformed/unreadable.

### Lệnh tái lập Phase C–E (khi máy còn ≥ 5–6 GB virtual commit trống)
```powershell
# 1. Khởi chạy AVD Medium_Phone trước (headless giảm tải GPU phần mềm)
$env:ANDROID_HOME = 'E:\Android\Sdk'
$env:ANDROID_AVD_HOME = 'E:\Android\AVD'
& 'E:\Android\Sdk\emulator\emulator.exe' -avd Medium_Phone -read-only -no-window -no-snapshot-load -no-snapshot-save -no-audio -no-boot-anim -gpu swiftshader_indirect

# 2. Khởi chạy Firebase Emulator (JBR 21) & seed dữ liệu demo
$env:JAVA_HOME = 'C:\Users\Khoa\.jdks\jbr-21.0.11'
$env:JAVA_TOOL_OPTIONS = '-Xmx384m -XX:MaxMetaspaceSize=192m'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Set-Location 'D:\UniFlow\build\tv1-timetable-worktree'
firebase.cmd emulators:start --config firebase/firebase.json --only auth,firestore --project demo-uniflow
node firebase/tests/emulator-smoke.mjs --seed

# 3. Cài 2 APK đã build và chạy instrumentation test qua ADB (tránh chạy Gradle song song làm tốn RAM)
$adb = 'E:\Android\Sdk\platform-tools\adb.exe'
& $adb install -r -t 'D:\UniFlow\build\tv1-timetable-worktree\android\app\build\outputs\apk\debug\app-debug.apk'
& $adb install -r -t 'D:\UniFlow\build\tv1-timetable-worktree\android\app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk'
& $adb shell am instrument -w -e class vn.hcmus.uniflow.feature.academic.FirestoreTimetableInstrumentedTest vn.hcmus.uniflow.test/androidx.test.runner.AndroidJUnitRunner

# 4. Chụp PNG nhị phân qua cmd (không dùng redirect '>' trực tiếp của PowerShell vì sẽ hỏng header PNG)
cmd /c """E:\Android\Sdk\platform-tools\adb.exe"" exec-out screencap -p > ""D:\UniFlow\build\tv1-timetable-worktree\docs\reports\pr-evidence\images\tv1\f102-main.png"""
```

---

## 17. Known limitations

1. **Giới hạn đồng bộ đa thiết bị (`Mutex` cục bộ):** `FirestoreTimetableRepository.save` dùng `Mutex` trong tiến trình + đọc `Source.SERVER` trước khi ghi, giúp chặn race condition trên cùng thiết bị nhưng **không** ngăn tuyệt đối concurrent writes từ hai thiết bị khác nhau nếu chưa có server-side transaction hoặc Cloud Function.
2. **Kiểm tra trùng lịch theo học kỳ:** `DetectScheduleConflict.conflicts` chỉ đối chiếu trong cùng `semesterId` (và bản ghi legacy có `semesterId == null`). Nếu hai học kỳ có ngày hiệu lực chồng lên nhau thì ca học khác `semesterId` chưa bị gắn cờ (cần Tech Lead chốt nghiệp vụ nếu muốn chặn xuyên học kỳ).
3. **Trường `title` lưu cứng `"Lịch học"`:** `FirestoreClassSessionMapper.toData` lưu `"title": "Lịch học"` và UI suy ra tên môn động từ `CourseRepository`; tránh lỗi stale title khi đổi tên môn, nhưng các trình đọc event thuần ngoài Timetable sẽ chỉ thấy `"Lịch học"` nếu không tự join `courseId`.
4. **Độ nghiêm ngặt của `FirestoreAcademicReferences`:** `FirestoreCourseRepository` và `FirestoreSemesterRepository` dùng `requireNotNull` cho `semesterId`/`courseName`/`label`; nếu document do TV4 tạo bị thiếu các trường này, flow kết hợp trên `TimetableViewModel` sẽ chuyển sang trạng thái `Error`.
5. **Artifact cục bộ untracked có sẵn:** `android/.kotlin/`, `android/hs_err_pid30008.log`, `android/replay_pid30008.log` (cùng `android/local.properties`, `android/app/src/debug/google-services.json`, `build/`) còn nằm trong worktree; tuyệt đối không commit.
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
- **Ghi chú tài liệu:** `UniFlow_Project_Scope_and_Development_Guide_v3.1.md` hiện có ở cả thư mục gốc và `docs/`; mô tả `CLASS` event hiện nằm tại [events-and-deadlines.md](../../schema/events-and-deadlines.md) (trên nhánh cũ `feature/tv1-academic@d77bbf0` từng có `timetable-class-events.md`).

---

## 19. PR readiness assessment

**Trạng thái đề xuất: `2. READY FOR DRAFT PR – Code và CI có thể review nhưng còn thiếu runtime evidence.`**

- **Đã đạt để review code/CI dưới dạng Draft PR:**
  - Phạm vi sạch đúng vertical slice `F1.02` + `F1.07`, không chạm mã dùng chung/TV2–TV5/Firebase Rules.
  - `testDebugUnitTest`: **93/93 PASS** (TV1 **43/43 PASS**).
  - `assembleDebug` (`app-debug.apk` `22,958,841` bytes) & `assembleDebugAndroidTest` (`608,471` bytes): **PASS**.
  - `lintDebug`: **PASS** (`0 errors`, 0 warning mới của TV1, 2 hint `AutoboxingStateCreation`).
  - Firebase Emulator Rules smoke (`demo-uniflow`): **PASS (`10/10`)**.
- **Điều kiện nâng trạng thái lên `READY FOR TECH LEAD REVIEW`:**
  1. Chạy thành công `FirestoreTimetableInstrumentedTest` trên `Medium_Phone` + `demo-uniflow` Emulator (lưu log chạy thực tế).
  2. Kiểm chứng đủ 12 tương tác UI, conflict warning + self-conflict exclusion, legacy non-overwrite và cách ly tài khoản `a@abc.cc` / `b@abc.cc`.
  3. Chụp đủ 8 ảnh PNG thực tế vào `docs/reports/pr-evidence/images/tv1/` và cập nhật `<section id="tv1">` trong [index.html](index.html#tv1) sang `<article>` có ảnh thật (trong một commit bổ sung trước khi đổi PR từ Draft sang Ready for review).
