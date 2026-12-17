## 1. Summary

- Triển khai vertical slice `P0` đầu tiên của TV1 cho **F1.02 – Timetable Management** và **F1.07 – Schedule Conflict Detection** (Màn hình 1.2) theo kiến trúc MVVM + Repository Pattern trên `feature/academic/`.
- Đồng bộ đầy đủ xử lý **Empty state khi chỉ có dữ liệu `LegacyClassInterval`** theo review của `huynhan2807` trên PR #19 (commit `e160650`), đồng thời chuẩn hóa **badge đếm tổng lịch theo ngày (`CLASS` + `LegacyClassInterval`)** ở chế độ tuần, kiểm tra timezone hợp lệ trong `legacyOccursOn` và đồng bộ trạng thái nhập ngày lỗi ở chế độ ngày (commit `96f3b9e`).
- Toàn bộ **113/113 unit test** (riêng `feature/academic`: **63/63 PASS**, gồm 20 regression test mới trong `TimetableDisplayStateTest`), `assembleDebug`, `assembleDebugAndroidTest`, `lintDebug` (`0 errors`) và `verify_site.py` đều **PASS** trên snapshot `96f3b9e`. `FirestoreTimetableInstrumentedTest` (`NOT RUN`) và minh chứng ảnh UI (`0/8`, `NOT VERIFIED`) đang chờ chạy trên Android Emulator khi đủ tài nguyên máy.

## 2. Feature scope

- **Trong phạm vi PR #19 (`P0`):**
  - **F1.02 – Timetable Management:** CRUD ca học lưu Firestore, xem theo `Tất cả` (`ALL`) / `Theo tuần` (`WEEK`) / `Theo ngày` (`DAY`), lọc theo thứ, xem chi tiết ca học và thẻ `LegacyClassInterval` chỉ xem.
  - **F1.07 – Schedule Conflict Detection:** Phát hiện trùng lịch theo instant thực tế (hằng tuần, một lần, khoảng ngày hiệu lực, biên timezone/midnight, kề giờ không trùng, loại trừ self-conflict khi sửa, đối chiếu cả legacy interval).
- **Ngoài phạm vi (không triển khai trong PR này):**
  - `F1.03` Timetable OCR Import (`P1`).
  - `F1.01` Dashboard, `F1.04` Academic Calendar, `F1.05` Deadline, `F1.11` Smart Reminder và toàn bộ `P1`/`P2` (`F1.06`, `F1.08`, `F1.09`, `F1.10`).
- **Phạm vi file thay đổi:** Chỉ chỉnh sửa trong `android/app/src/{main,test,androidTest}/java/vn/hcmus/uniflow/feature/academic/` và `docs/reports/pr-evidence/` (`index.html#tv1`, `TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md`, `TV1_TIMETABLE_PR_BODY.md`, `tv1/PR19_PRE_PUSH_REVIEW.md`). Không chạm `core/`, `navigation/`, `MainActivity.kt`, `firebase/firestore.rules`, `android/app/build.gradle.kts`, `android/gradle/libs.versions.toml`, `android/gradle.properties`, root `index.html` hay code của TV2–TV5.

## 3. Architecture

- **Navigation & Session scoping:** `AcademicNavGraph` lắng nghe `FirebaseServices.authRepository.state`, mount `TimetableScreen` trong nhánh `AuthState.SignedIn(uid, _)` với ViewModel key `"timetable:$uid"` và `key(uid)`.
- **State & UI (`TimetableViewModel`, `TimetableScreen`):**
  - `TimetableViewModel` hợp nhất `SemesterRepository.observeSemesters(uid)`, `CourseRepository.observeCourses(uid)` (read-only từ TV4) và `TimetableRepository.observe(uid)` thành `TimetableUiState` (`Loading`, `Ready`, `Error`).
  - `TimetableContent` dùng `buildTimetableDisplayState(...)` bọc trong `remember(...)` để tạo `TimetableDisplayState` dùng chung cho danh sách `CLASS`, `visibleLegacy`, `weekClassesByDay`, `weekLegacyByDay` (`dayScheduleCount`) và `emptyMessage` — loại bỏ hoàn toàn việc tính tách rời gây lệch giữa Empty state và danh sách legacy.
- **Repository (`FirestoreTimetableRepository`) & UseCase (`DetectScheduleConflict`):** Giữ luồng `UI -> ViewModel -> DetectScheduleConflict / TimetableRepository -> Firestore -> UiState`; không thay đổi shared foundation hay dependency Gradle/Firebase.

## 4. Firestore contract

- **Collections sử dụng:**
  - `users/{uid}/events/{eventId}` (`type == "CLASS"`, Read + Create + Update + Delete, thuộc sở hữu TV1; query single-field `whereEqualTo("type", "CLASS")`, không cần composite index).
  - `users/{uid}/semesters/{semesterId}` và `users/{uid}/courses/{courseId}` (Read-only qua `FirestoreSemesterRepository` và `FirestoreCourseRepository`, thuộc sở hữu TV4).
- **Trường lưu chuẩn của document `CLASS`:** Theo [docs/schema/events-and-deadlines.md](https://github.com/MartialKingHcmus/UniFlow/blob/develop/docs/schema/events-and-deadlines.md): `type` (`"CLASS"`), `title` (`"Lịch học"`), `startAt`, `endAt`, `timezone`, `temporalKind` (`"INTERVAL"`), `sourceType` (`"TIMETABLE"`), `sourceId`, `semesterId`, `courseId`, `weekday`, `startMinute`, `endMinute`, `room`, `effectiveFrom`, `effectiveUntil`, `repeatsWeekly`, `createdAt`, `updatedAt`.
- **Bảo mật & Rules:**
  - `FirestoreTimetableRepository` xác minh `auth.currentUid() == uid` trước/sau khi đọc server ở `save`/`delete` và đóng listener ngay nếu lệch UID.
  - `firebase/firestore.rules` không đổi trong PR này (`owner(uid)` + `validEvent()` giữ nguyên); `validClassEvent` được tách sang PR Rules riêng theo A05 ([docs/development/FOUNDATION_ROADMAP_A04_A05_A06.md](https://github.com/MartialKingHcmus/UniFlow/blob/develop/docs/development/FOUNDATION_ROADMAP_A04_A05_A06.md)).
  - Không commit secret, `android/local.properties`, `android/app/src/debug/google-services.json`, crash logs hay thư mục `build/`.

## 5. Implementation details

- **CRUD & Conflict Detection (`83ac1b4`, `fce5405`, `fb717f5`, `c60d5c2`):**
  - `SessionEditor`: chọn Học kỳ/Môn học từ TV4, bật/tắt `"Lặp hằng tuần"` (tự đồng bộ thứ và `effectiveUntil = effectiveFrom` khi học một lần), validation inline, trim khoảng trắng trước khi lưu, cảnh báo `"Cảnh báo trùng lịch: ..."` hiển thị tên môn/tiêu đề và khung giờ xung đột, khóa nút Lưu khi đang trùng, loại trừ `editing.id` khỏi self-conflict.
  - `FirestoreTimetableRepository.save`: khóa `Mutex` trong tiến trình, đọc `Source.SERVER` kiểm tra trùng cả `classes` và `legacy` trước khi ghi, ánh xạ lỗi `FirebaseFirestoreException` dễ hiểu.
- **Tương thích legacy & sửa lỗi Empty state theo review PR #19 (`e160650`, `96f3b9e`):**
  - `FirestoreClassSessionMapper`: đọc an toàn bản ghi thiếu trường tùy chọn, giá trị `null`, `weekday` sai định dạng, lệch `firstOccurrence` thành `LegacyClassInterval` chỉ xem (`LegacyDetailDialog`), không bao giờ tự ghi đè ngược lên server; document lỗi hoàn toàn được đếm vào `unreadableCount` thay vì làm crash màn hình.
  - **Sửa Empty state (`e160650`):** Đưa lọc `visibleLegacy` lên trước `when (viewMode)` trong `buildTimetableDisplayState(...)`, bổ sung `DetectScheduleConflict.legacyOccursOnWeekday(...)` cho lọc theo thứ ở chế độ `ALL`, khử trùng `distinctBy { it.id }`, loại legacy có interval/timezone lỗi, và chỉ hiển thị `emptyMessage` ở `ALL`/`WEEK`/`DAY` khi **cả `CLASS` quản lý lẫn `visibleLegacy` đều rỗng**.
  - **Đồng bộ badge đếm ngày & biên lỗi (`96f3b9e`):** Bổ sung `weekLegacyByDay` và `dayScheduleCount(day)` (tổng `CLASS` + `LegacyClassInterval` hợp lệ) trên dải 7 chip ở `WEEK` để khớp đúng danh sách khi chuyển sang `DAY`; bổ sung `!isKnownTimezone(timezone)` trong `DetectScheduleConflict.legacyOccursOn`; ẩn mục legacy ở `DAY` khi ô nhập ngày đang lỗi `dayDateInputInvalid`.

## 6. Test results

- Kết quả build, unit test và lint mới nhất được chạy trực tiếp trên code snapshot **`96f3b9e`** (Windows 10/11, Android Studio JBR `25.0.3` cho Gradle `9.6.0` / AGP `9.4.1` / Kotlin `2.2.10`, Android SDK `E:\Android\Sdk`; commit tài liệu nằm ngay sau `96f3b9e` chỉ cập nhật báo cáo trong `docs/reports/pr-evidence/`, **không thay đổi mã Kotlin hay Rules**).

| Check | Result |
|---|---|
| Academic unit tests | 63/63 PASS |
| Repository unit tests | 113/113 PASS |
| Regression tests (`TimetableDisplayStateTest`) | 20/20 PASS (`12` từ `e160650` + `8` từ `96f3b9e`) |
| assembleDebug | PASS (`app-debug.apk`: `23,093,076` bytes) |
| assembleDebugAndroidTest | PASS (`app-debug-androidTest.apk`: `608,471` bytes) |
| lintDebug | PASS, 0 errors (`11` warnings cũ ngoài TV1, `2` hints TV1) |
| Firebase Auth/Firestore smoke | 10/10 PASS (`demo-uniflow` Rules & setup) |
| Site verification (`scripts/verify_site.py`) | PASS |
| Timetable instrumentation (`FirestoreTimetableInstrumentedTest`) | NOT RUN |
| UI runtime | NOT VERIFIED |
| UI screenshots | 0/8 |
| Firebase Cloud | NOT TESTED |

- **Chi tiết phân bố test & lint trên `96f3b9e`:**
  - `feature/academic`: `TimetableTest` (`18/18`), `FirestoreClassSessionMapperTest` (`12/12`), `TimetableViewModelTest` (`13/13`), `TimetableDisplayStateTest` (`20/20`) → **63/63 PASS**. Toàn repo (`18` XML suites): **113 tests, 113 passed, 0 failures, 0 errors, 0 skipped**.
  - `lintDebug`: `0 errors`, **11 existing warnings outside TV1** (`libs.versions.toml`: 6, `feature/career`: 4 `ModifierParameter`, `core/firebase/FirebaseServices.kt:29`: 1 `StaticFieldLeak`) và **2 preexisting TV1 lint hints** (`AutoboxingStateCreation` tại `TimetableScreen.kt:221, 694`).

### Phân biệt kiểm thử Rules smoke và Timetable instrumentation

- **Firebase Auth/Firestore Emulator smoke `10/10 PASS`** (`node firebase/tests/emulator-smoke.mjs` trên `demo-uniflow`) chỉ xác minh Firestore Rules cơ bản và cấu hình Emulator.
- Nó **KHÔNG thay thế** `FirestoreTimetableInstrumentedTest`.
- PR này **không tuyên bố Timetable instrumentation đã PASS** — trạng thái `FirestoreTimetableInstrumentedTest` hiện tại vẫn là **`NOT RUN`**.

## 7. UI evidence status

- **Trạng thái ảnh UI:** **`NOT VERIFIED (0/8)`** — chưa có ảnh mới trong `docs/reports/pr-evidence/images/tv1/`; không tái sử dụng ảnh cũ ngày `03/12/2026` và không dùng mockup thay thế.
- **Tài liệu trên nhánh PR:**
  - Mục minh chứng: [docs/reports/pr-evidence/index.html#tv1](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/index.html#tv1)
  - Báo cáo kỹ thuật 19 mục: [TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md)
  - Báo cáo Pre-push Review PR #19: [docs/reports/pr-evidence/tv1/PR19_PRE_PUSH_REVIEW.md](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/tv1/PR19_PRE_PUSH_REVIEW.md)
  - Quy chuẩn minh chứng của repo: [docs/development/PR_UI_EVIDENCE.md](https://github.com/MartialKingHcmus/UniFlow/blob/develop/docs/development/PR_UI_EVIDENCE.md)

### Hạn chế môi trường Emulator

- Intel Iris Xe hiện sử dụng Vulkan `1.2.190`.
- Mức yêu cầu của Emulator graphics path là Vulkan `1.3.240`.
- Emulator fallback sang Lavapipe/SwiftShader.
- Có lỗi `Failed to load opengl32sw`.
- AVD `Medium_Phone` (`android-36/google_apis_playstore/x86_64`) yêu cầu `2,560 MB` RAM.
- Virtual commit còn trống không đủ để khởi động Emulator ổn định (từng đo `2.23–2.57 GB / 32.77 GB` và timeout `emulator-5554 offline` sau 180s).

Đây là giới hạn môi trường kiểm thử cục bộ, không phải kết quả xác nhận source code có lỗi.

## 8. Known limitations

1. **Conflict Detection hiện được thực hiện phía client:** `FirestoreTimetableRepository.save` dùng `Mutex` trong tiến trình + đọc `Source.SERVER` trước khi ghi, nên **không bảo đảm chống concurrent writes tuyệt đối giữa nhiều thiết bị** nếu chưa có server-side transaction hoặc Cloud Function.
2. **A04 Session chưa hoàn thiện:** `MainActivity.kt` chưa reset `RootNavGraph` navigation state theo UID; `FirestoreCourseRepository`/`FirestoreSemesterRepository` chưa tự kiểm tra lại `auth.currentUid()`; các test phiên `S-01`..`S-10` vẫn đang mở.
3. **A05 Rules cần tiếp tục được kiểm thử:** `validClassEvent` tách sang PR Rules riêng kèm đầy đủ test ALLOW/DENY và cập nhật đồng bộ fixture test.
4. **A06 shared contract còn phụ thuộc các thành viên:** Cần đồng bộ `CourseRef`/`SemesterRef` (`TV4`), `AvailabilityRepository` (`TV3`), `LinkedEventRepository` (`TV5`/`TV3`), `Deadline`, và CRUD `semesters`/`courses` của `TV4` (hiện `FirestoreCourseRepository`/`FirestoreSemesterRepository` dùng `requireNotNull`, nếu document TV4 thiếu trường sẽ đưa UI về trạng thái `Error`).
5. **Kiểm tra trùng lịch theo `semesterId`:** Hiện chỉ chặn trùng trong cùng học kỳ (và bản ghi legacy có `semesterId == null`).
6. **Firebase Cloud chưa được kiểm thử** (chỉ chạy local `demo-uniflow` Emulator; không deploy Rules/Functions lên Cloud) và `FirebaseServices.kt:20` hardcode `10.0.2.2` nên máy thật qua USB không kết nối được Emulator cục bộ.

## 9. Reviewer verification instructions

- **Lệnh và các bước để reviewer kiểm tra lại (PowerShell 5.1):**
  - **Bước 1 – Unit tests, debug APK & lint** *(mở PowerShell bên trong repository/worktree)*:
    ```powershell
    $repoRoot = (git rev-parse --show-toplevel).Trim()
    $env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
    $env:ANDROID_HOME = 'E:\Android\Sdk'
    $env:GRADLE_OPTS = '-Xmx256m'
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

    Set-Location (Join-Path $repoRoot 'android')
    .\gradlew.bat testDebugUnitTest assembleDebug assembleDebugAndroidTest lintDebug --no-daemon --no-configuration-cache --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' --console=plain

    # Trở về repository root trước khi chạy các lệnh dùng đường dẫn tương đối
    Set-Location $repoRoot
    ```
  - **Bước 2 – Firebase Auth/Firestore Emulator (tách 2 terminal):**
    - *Terminal A* — khởi chạy và giữ Emulator đang chạy:
      ```powershell
      $repoRoot = (git rev-parse --show-toplevel).Trim()
      Set-Location $repoRoot
      # Đảm bảo JAVA_HOME trỏ JDK 21 (ví dụ JBR 21) nếu java mặc định không tương thích Emulator
      firebase emulators:start --config firebase/firebase.json --only auth,firestore --project demo-uniflow
      ```
    - *Terminal B* — chạy smoke test và seed dữ liệu demo từ repository root (khi Terminal A đã sẵn sàng):
      ```powershell
      $repoRoot = (git rev-parse --show-toplevel).Trim()
      Set-Location $repoRoot
      node firebase/tests/emulator-smoke.mjs
      node firebase/tests/emulator-smoke.mjs --seed
      ```
  - **Bước 3 – Instrumentation test từ repository root** *(chạy trên Terminal B khi Emulator đang chạy và AVD kết nối tới `10.0.2.2`)*:
    ```powershell
    Set-Location $repoRoot
    adb install -r -t android/app/build/outputs/apk/debug/app-debug.apk
    adb install -r -t android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
    adb shell am instrument -w -e class vn.hcmus.uniflow.feature.academic.FirestoreTimetableInstrumentedTest vn.hcmus.uniflow.test/androidx.test.runner.AndroidJUnitRunner
    ```
  - **Bước 4 – Kiểm tra tài liệu tĩnh từ repository root:**
    ```powershell
    Set-Location $repoRoot
    python -X utf8 scripts/verify_site.py
    ```

## 10. Acceptance checklist

- **Peer reviewer độc lập (khác tác giả):** `huynhan2807` (đang ở trạng thái `CHANGES_REQUESTED` tại `2a135ca`; cần review lại sau khi cập nhật mô tả PR, push sửa lỗi Empty state `e160650` + `96f3b9e`, và bổ sung minh chứng runtime).
- **Tech Lead / Producer & consumer:** Không đổi shared core/Rules trong PR này; vẫn cần Tech Lead duyệt ranh giới A04/A05/A06 và quy tắc trùng lịch cùng `semesterId`; TV4 (`semesters`/`courses`) và TV3 (`AvailabilityRepository`) giữ nguyên contract hiện hành.

- [ ] Kiểm tra phù hợp với loại PR đã đạt trên commit đã nêu. *(Đã đạt `testDebugUnitTest` 113/113 — TV1 63/63, `assembleDebug`, `assembleDebugAndroidTest`, `lintDebug` 0 errors và Rules smoke 10/10; còn thiếu `FirestoreTimetableInstrumentedTest` và kiểm tra UI runtime trên Emulator.)*
- [ ] Tiêu chí nghiệm thu, UI state và edge case áp dụng đã được kiểm tra. *(Đã kiểm tra qua 63 unit test TV1 gồm 20 regression test Empty state & badge count cho legacy; chưa nghiệm thu runtime 12 tương tác UI và 8 ảnh.)*
- [ ] Thay đổi quyền, Rules và cách ly người dùng có bằng chứng allow/deny phù hợp. *(`emulator-smoke.mjs` đạt 10/10 trên `demo-uniflow`; cách ly A/B trên UI và `FirestoreTimetableInstrumentedTest` chưa chạy.)*
- [x] Config local, secret, thông tin xác thực và build output nằm ngoài commit. *(Đã kiểm tra không commit `local.properties`, `google-services.json`, `hs_err_pid30008.log`, `replay_pid30008.log`, `how e160650`, `.kotlin/`, `build/`.)*
- [x] Thay đổi nằm đúng phạm vi. Contract, migration và rollback được ghi khi áp dụng. *(Chỉ nằm trong `feature/academic/` và `docs/reports/pr-evidence/`.)*
- [ ] Minh chứng và tài liệu đủ để reviewer lặp lại kiểm tra. *(Đã có báo cáo 19 mục, Pre-push Review và lệnh tái lập; còn thiếu 8 ảnh PNG runtime trong `docs/reports/pr-evidence/images/tv1/`.)*
- [ ] Đã có review theo quy trình trong [docs/development/GIT_WORKFLOW.md](https://github.com/MartialKingHcmus/UniFlow/blob/develop/docs/development/GIT_WORKFLOW.md). *(Đang xử lý `CHANGES_REQUESTED` từ `huynhan2807` trên PR #19.)*
