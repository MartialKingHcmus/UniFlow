## 1. Summary

- Triển khai vertical slice `P0` đầu tiên của TV1 cho **F1.02 – Timetable Management** và **F1.07 – Schedule Conflict Detection** (Màn hình 1.2) theo kiến trúc MVVM + Repository Pattern trên `feature/academic/`.
- Khắc phục đầy đủ các góp ý review PR #19 của `huynhan2807`: sửa **Empty state khi chỉ có `LegacyClassInterval`** ở cả `ALL`/`WEEK`/`DAY` (`e160650`), chuẩn hóa **badge đếm tổng lịch theo ngày (`CLASS` + `LegacyClassInterval`)** (`96f3b9e`), củng cố **`FirestoreTimetableInstrumentedTest`** cho Android API 36 + Firebase Emulator (`37f6f54`), bổ sung **8 ảnh UI thật** và hướng dẫn tạo dữ liệu legacy cho reviewer.
- Toàn bộ **113/113 unit test** (`feature/academic`: **63/63 PASS**, gồm 20 regression test trong `TimetableDisplayStateTest`), `assembleDebug`, `assembleDebugAndroidTest`, `lintDebug` (`0 errors`), `verify_site.py`, Firebase smoke (`10/10 PASS`), **`FirestoreTimetableInstrumentedTest` (`1/1 PASS`, `18.354s`)** và **8/8 ảnh UI thật** trên Android Emulator `Medium_Phone` + Firebase Emulator `demo-uniflow` đều đã đạt (**Firebase Cloud: `NOT TESTED`**).

## 2. Feature scope

- **Trong phạm vi PR #19 (`P0`):**
  - **F1.02 – Timetable Management:** CRUD ca học lưu Firestore, xem theo `Tất cả` (`ALL`) / `Theo tuần` (`WEEK`) / `Theo ngày` (`DAY`), lọc theo thứ, xem chi tiết ca học và thẻ `LegacyClassInterval` chỉ xem.
  - **F1.07 – Schedule Conflict Detection:** Phát hiện trùng lịch theo instant thực tế (hằng tuần, một lần, khoảng ngày hiệu lực, biên timezone/midnight, kề giờ không trùng, loại trừ self-conflict khi sửa, đối chiếu cả legacy interval).
- **Ngoài phạm vi (không triển khai trong PR này):**
  - `F1.03` Timetable OCR Import (`P1`).
  - `F1.01` Dashboard, `F1.04` Academic Calendar, `F1.05` Deadline, `F1.11` Smart Reminder và toàn bộ `P1`/`P2` (`F1.06`, `F1.08`, `F1.09`, `F1.10`).
- **Phạm vi file thay đổi:** Chỉ chỉnh sửa trong `android/app/src/{main,test,androidTest}/java/vn/hcmus/uniflow/feature/academic/` và `docs/reports/pr-evidence/` (`index.html#tv1`, `images/tv1/*.png`, `TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md`, `TV1_TIMETABLE_PR_BODY.md`, `tv1/PR19_PRE_PUSH_REVIEW.md`). Không chạm `core/`, `navigation/`, `MainActivity.kt`, `firebase/firestore.rules`, `android/app/build.gradle.kts`, `android/gradle/libs.versions.toml`, `android/gradle.properties`, root `index.html` hay code của TV2–TV5.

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
- **Củng cố Emulator instrumentation (`37f6f54`):**
  - Thêm preflight kiểm tra kết nối TCP tới Auth (`10.0.2.2:9099`) và Firestore (`10.0.2.2:8080`), gọi `auth.signOut()` và `auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)` (tránh vướng Play Integrity / reCAPTCHA trên API 36), dùng helper `awaitTask(..., seconds = 30L)` và `withTimeout(30_000)`.

## 6. Test results

- Kết quả build, unit test, lint và instrumentation mới nhất được chạy trực tiếp trên code snapshot **`37f6f54`** (Windows 10/11, Android Studio JBR `25.0.3` cho Gradle `9.6.0` / AGP `9.4.1` / Kotlin `2.2.10`, Android SDK `E:\Android\Sdk`, AVD `Medium_Phone` API 36, Firebase Emulator `demo-uniflow` trên JBR `21.0.11`; commit tài liệu nằm ngay sau `37f6f54` chỉ thêm 8 ảnh PNG và đồng bộ báo cáo trong `docs/reports/pr-evidence/`, **không thay đổi mã Kotlin hay Rules**).

| Check | Result |
|---|---|
| Academic unit tests | 63/63 PASS |
| Repository unit tests | 113/113 PASS |
| Regression tests (`TimetableDisplayStateTest`) | 20/20 PASS (`12` từ `e160650` + `8` từ `96f3b9e`) |
| assembleDebug | PASS (`app-debug.apk`: `23,093,076` bytes) |
| assembleDebugAndroidTest | PASS (`app-debug-androidTest.apk`: `620,916` bytes) |
| lintDebug | PASS, 0 errors (`11` warnings cũ ngoài TV1, `2` hints TV1) |
| Firebase Auth/Firestore smoke | 10/10 PASS (`demo-uniflow` Rules & setup) |
| Timetable instrumentation (`FirestoreTimetableInstrumentedTest`) | 1/1 PASS (`OK (1 test)`, `Time: 18.354s`) |
| UI runtime (12 tương tác + legacy + A/B) | VERIFIED |
| UI screenshots | 8/8 (`docs/reports/pr-evidence/images/tv1/*.png`) |
| Site verification (`scripts/verify_site.py`) | PASS |
| Firebase Cloud | NOT TESTED |

- **Chi tiết phân bố test & lint trên `37f6f54`:**
  - `feature/academic`: `TimetableTest` (`18/18`), `FirestoreClassSessionMapperTest` (`12/12`), `TimetableViewModelTest` (`13/13`), `TimetableDisplayStateTest` (`20/20`) → **63/63 PASS**. Toàn repo (`18` XML suites): **113 tests, 113 passed, 0 failures, 0 errors, 0 skipped**.
  - `lintDebug`: `0 errors`, **11 existing warnings outside TV1** (`libs.versions.toml`: 6, `feature/career`: 4 `ModifierParameter`, `core/firebase/FirebaseServices.kt:29`: 1 `StaticFieldLeak`) và **2 preexisting TV1 lint hints** (`AutoboxingStateCreation` tại `TimetableScreen.kt:221, 694`).

### Phân biệt kiểm thử Rules smoke và Timetable instrumentation

- **Firebase Auth/Firestore Emulator smoke `10/10 PASS`** (`node firebase/tests/emulator-smoke.mjs` trên `demo-uniflow`) xác minh Firestore Rules cơ bản và cấu hình Emulator.
- **`FirestoreTimetableInstrumentedTest` (`1/1 PASS`, `18.354s`)** chạy trực tiếp qua `am instrument` trên AVD `Medium_Phone` kết nối Emulator `demo-uniflow`, kiểm chứng end-to-end CRUD, chặn trùng lịch, đọc legacy/malformed, chặn UID ngoại lai và xác nhận `legacy` 5 trường không bị ghi đè trên Firestore server.

## 7. UI evidence status

- **Trạng thái ảnh UI:** **`VERIFIED (8/8)`** — toàn bộ ảnh được chụp trực tiếp từ ứng dụng chạy trên AVD `Medium_Phone` API 36 kết nối Firebase Emulator `demo-uniflow` (không dùng ảnh cũ `03/12/2026` và không dùng mockup).
- **Trang minh chứng & báo cáo trên nhánh PR:**
  - Mục minh chứng: [docs/reports/pr-evidence/index.html#tv1](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/index.html#tv1)
  - Báo cáo kỹ thuật 19 mục: [TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md)
  - Báo cáo Pre-push Review PR #19: [docs/reports/pr-evidence/tv1/PR19_PRE_PUSH_REVIEW.md](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/tv1/PR19_PRE_PUSH_REVIEW.md)
  - Quy chuẩn minh chứng của repo: [docs/development/PR_UI_EVIDENCE.md](https://github.com/MartialKingHcmus/UniFlow/blob/develop/docs/development/PR_UI_EVIDENCE.md)
- **8 ảnh UI thật tại `docs/reports/pr-evidence/images/tv1/`:**
  1. [f102-main.png](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/images/tv1/f102-main.png) — Màn hình chính `Tất cả` (`A101` hằng tuần & `B202` một lần).
  2. [f102-week-view.png](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/images/tv1/f102-week-view.png) — Chế độ `Theo tuần` với badge `T2 14 (1)`, `T5 17 (1)`.
  3. [f102-day-view.png](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/images/tv1/f102-day-view.png) — Chế độ `Theo ngày` nhảy tới `Thứ Hai · 2026-12-14`.
  4. [f102-create-form.png](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/images/tv1/f102-create-form.png) — Form `Thêm ca học` báo lỗi `"Nhập phòng học"`.
  5. [f102-create-success.png](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/images/tv1/f102-create-success.png) — Banner `"Đã lưu ca học"` và thẻ `Phòng A101`.
  6. [f102-class-detail.png](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/images/tv1/f102-class-detail.png) — `ClassDetailDialog` đầy đủ metadata và nút `Xóa`/`Đóng`/`Sửa`.
  7. [f107-conflict-warning.png](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/images/tv1/f107-conflict-warning.png) — Cảnh báo trùng lịch `F1.07` và khóa nút `Thêm ca`.
  8. [f102-legacy-detail.png](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/images/tv1/f102-legacy-detail.png) — `LegacyDetailDialog` (chỉ xem) trên nền `"1 bản ghi không có khoảng giờ hợp lệ."` (không hiện Empty state song song).

### Lưu ý môi trường Emulator khi tái lập

- Driver Intel Iris Xe hiện có Vulkan `1.2.190` (thấp hơn `1.3.240`), Emulator chạy bằng SwiftShader (`-gpu swiftshader_indirect`).
- AVD `Medium_Phone` (`android-36/google_apis_playstore/x86_64`) yêu cầu `2,560 MB` RAM guest; trên máy ít RAM nên khởi chạy headless (`-read-only -no-window -no-snapshot-load -no-audio -no-boot-anim`) trước rồi chạy `cmd package compile -m speed-profile -f vn.hcmus.uniflow` và `vn.hcmus.uniflow.test` để tránh ANR lúc `am instrument` nạp APK lần đầu.

## 8. Known limitations

1. **Conflict Detection hiện được thực hiện phía client:** `FirestoreTimetableRepository.save` dùng `Mutex` trong tiến trình + đọc `Source.SERVER` trước khi ghi, nên **không bảo đảm chống concurrent writes tuyệt đối giữa nhiều thiết bị** nếu chưa có server-side transaction hoặc Cloud Function.
2. **A04 Session chưa hoàn thiện:** `MainActivity.kt` chưa reset `RootNavGraph` navigation state theo UID; `FirestoreCourseRepository`/`FirestoreSemesterRepository` chưa tự kiểm tra lại `auth.currentUid()`; các test phiên `S-01`..`S-10` vẫn đang mở.
3. **A05 Rules cần tiếp tục được kiểm thử:** `validClassEvent` tách sang PR Rules riêng kèm đầy đủ test ALLOW/DENY và cập nhật đồng bộ fixture test.
4. **A06 shared contract còn phụ thuộc các thành viên:** Cần đồng bộ `CourseRef`/`SemesterRef` (`TV4`), `AvailabilityRepository` (`TV3`), `LinkedEventRepository` (`TV5`/`TV3`), `Deadline`, và CRUD `semesters`/`courses` của `TV4` (hiện `FirestoreCourseRepository`/`FirestoreSemesterRepository` dùng `requireNotNull`, nếu document TV4 thiếu trường sẽ đưa UI về trạng thái `Error`).
5. **Kiểm tra trùng lịch theo `semesterId`:** Hiện chỉ chặn trùng trong cùng học kỳ (và bản ghi legacy có `semesterId == null`).
6. **Firebase Cloud chưa được kiểm thử** (chỉ chạy local `demo-uniflow` Emulator; không deploy Rules/Functions lên Cloud) và `FirebaseServices.kt:20` hardcode `10.0.2.2` nên máy thật qua USB không kết nối được Emulator cục bộ.

## 9. Reviewer verification instructions

- **Lệnh và các bước để reviewer kiểm tra lại (PowerShell 5.1):**
  - **Bước 1 – Unit tests, debug APK & lint** _(mở PowerShell bên trong repository/worktree)_:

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
    - _Terminal A_ — khởi chạy và giữ Emulator đang chạy:
      ```powershell
      $repoRoot = (git rev-parse --show-toplevel).Trim()
      Set-Location $repoRoot
      # Đảm bảo JAVA_HOME trỏ JDK 21 (ví dụ JBR 21) nếu java mặc định không tương thích Emulator
      firebase emulators:start --config firebase/firebase.json --only auth,firestore --project demo-uniflow
      ```
    - _Terminal B_ — chạy smoke test và seed dữ liệu demo từ repository root (khi Terminal A đã sẵn sàng):
      ```powershell
      $repoRoot = (git rev-parse --show-toplevel).Trim()
      Set-Location $repoRoot
      node firebase/tests/emulator-smoke.mjs
      node firebase/tests/emulator-smoke.mjs --seed
      ```
  - **Bước 3 – Instrumentation test từ repository root** _(chạy trên Terminal B khi Emulator đang chạy và AVD kết nối tới `10.0.2.2`)_:
    ```powershell
    Set-Location $repoRoot
    adb install -r -t android/app/build/outputs/apk/debug/app-debug.apk
    adb install -r -t android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
    # (Tuỳ chọn trên AVD API 36 chạy SwiftShader chậm để tránh startup ANR)
    adb shell cmd package compile -m speed-profile -f vn.hcmus.uniflow
    adb shell cmd package compile -m speed-profile -f vn.hcmus.uniflow.test
    adb shell am instrument -w -e class vn.hcmus.uniflow.feature.academic.FirestoreTimetableInstrumentedTest vn.hcmus.uniflow.test/androidx.test.runner.AndroidJUnitRunner
    ```
  - **Bước 3b – Tạo & xóa dữ liệu legacy để kiểm tra Empty state** _(chạy trên Terminal B khi Emulator đang chạy; dùng trước khi tạo `CLASS` mới trong app)_:
    ```powershell
    # 1. Đăng nhập tài khoản demo a@abc.cc lấy idToken & uid từ Auth Emulator
    $authResp = Invoke-RestMethod -Method Post `
      -Uri 'http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=fake-api-key' `
      -ContentType 'application/json' `
      -Body (@{ email = 'a@abc.cc'; password = '12345678'; returnSecureToken = $true } | ConvertTo-Json)
    $uid = $authResp.localId
    $headers = @{ Authorization = "Bearer $($authResp.idToken)" }
    $baseEvents = "http://127.0.0.1:8080/v1/projects/demo-uniflow/databases/(default)/documents/users/$uid/events"

    # 2. Seed legacy-demo (5 trường chuẩn), malformed-demo (trường lỗi nhẹ) & unreadable-demo (múi giờ lỗi)
    $legacyBody = @{
      fields = @{
        type = @{ stringValue = 'CLASS' }; title = @{ stringValue = 'Lịch cũ học kỳ' }
        timezone = @{ stringValue = 'Asia/Ho_Chi_Minh' }
        startAt = @{ timestampValue = '2026-12-14T01:00:00Z' }; endAt = @{ timestampValue = '2026-12-14T02:30:00Z' }
      }
    } | ConvertTo-Json -Depth 5
    Invoke-RestMethod -Method Patch -Uri "$baseEvents/legacy-demo" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body ([System.Text.Encoding]::UTF8.GetBytes($legacyBody)) | Out-Null

    $malformedBody = @{
      fields = @{
        type = @{ stringValue = 'CLASS' }; title = @{ stringValue = 'Lịch cũ thiếu trường' }
        timezone = @{ stringValue = 'Asia/Ho_Chi_Minh' }
        startAt = @{ timestampValue = '2026-12-16T01:00:00Z' }; endAt = @{ timestampValue = '2026-12-16T02:30:00Z' }
        weekday = @{ stringValue = 'unknown' }; repeatsWeekly = @{ nullValue = $null }
      }
    } | ConvertTo-Json -Depth 5
    Invoke-RestMethod -Method Patch -Uri "$baseEvents/malformed-demo" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body ([System.Text.Encoding]::UTF8.GetBytes($malformedBody)) | Out-Null

    $unreadableBody = @{
      fields = @{
        type = @{ stringValue = 'CLASS' }; title = @{ stringValue = 'Lịch lỗi múi giờ' }
        timezone = @{ stringValue = 'bad/zone' }
        startAt = @{ timestampValue = '2026-12-15T01:00:00Z' }; endAt = @{ timestampValue = '2026-12-15T02:30:00Z' }
      }
    } | ConvertTo-Json -Depth 5
    Invoke-RestMethod -Method Patch -Uri "$baseEvents/unreadable-demo" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body ([System.Text.Encoding]::UTF8.GetBytes($unreadableBody)) | Out-Null
    ```
    - Kiểm tra trên app (đăng nhập `a@abc.cc` / `12345678`, mở tab `Academic`, bấm `Làm mới`):
      1. Tab `Tất cả`: hiện banner `"1 bản ghi không có khoảng giờ hợp lệ."` và mục `"Lịch cũ · chỉ xem"` (`Lịch cũ học kỳ`, `Lịch cũ thiếu trường`), **không** hiện thông báo `"Chưa có ca học nào trong học kỳ này."`.
      2. Tab `Theo tuần`: nhảy tới tuần `2026-12-14 → 2026-12-20`, thấy badge `T2 14 (1)`, `T4 16 (1)` và mục `"Lịch cũ · chỉ xem"`, **không** hiện thông báo trống.
      3. Tab `Theo ngày`: nhảy tới `2026-12-14`, thấy `Lịch cũ học kỳ`, **không** hiện thông báo trống; bấm thẻ `Lịch cũ học kỳ` mở `LegacyDetailDialog` (chỉ có nút `Đóng`).
      4. Kiểm tra không ghi đè & dọn dữ liệu:
         ```powershell
         $after = Invoke-RestMethod -Method Get -Uri "$baseEvents/legacy-demo" -Headers $headers
         $after.fields.PSObject.Properties.Name # Chỉ gồm: endAt, startAt, timezone, title, type (không có repeatsWeekly)
         foreach ($id in @('legacy-demo', 'malformed-demo', 'unreadable-demo')) {
           Invoke-RestMethod -Method Delete -Uri "$baseEvents/$id" -Headers $headers | Out-Null
         }
         ```
  - **Bước 4 – Kiểm tra tài liệu tĩnh từ repository root:**
    ```powershell
    Set-Location $repoRoot
    python -X utf8 scripts/verify_site.py
    ```

## 10. Acceptance checklist

- **Peer reviewer độc lập (khác tác giả):** `huynhan2807` (cần review lại sau khi cập nhật nhánh `feature/tv1-timetable-conflict-p0` với `e160650`, `96f3b9e`, `37f6f54` và 8 ảnh UI + instrumentation `PASS`).
- **Tech Lead / Producer & consumer:** Không đổi shared core/Rules trong PR này; vẫn cần Tech Lead duyệt ranh giới A04/A05/A06 và quy tắc trùng lịch cùng `semesterId`; TV4 (`semesters`/`courses`) và TV3 (`AvailabilityRepository`) giữ nguyên contract hiện hành.

- [x] Kiểm tra phù hợp với loại PR đã đạt trên commit đã nêu. _(`testDebugUnitTest` 113/113 — TV1 63/63, `assembleDebug`, `assembleDebugAndroidTest`, `lintDebug` 0 errors, Rules smoke 10/10, `verify_site.py` và `FirestoreTimetableInstrumentedTest` `1/1 PASS` trên `37f6f54`; `Firebase Cloud` giữ `NOT TESTED`.)_
- [x] Tiêu chí nghiệm thu, UI state và edge case áp dụng đã được kiểm tra. _(Đã kiểm chứng 63 unit test TV1 gồm 20 regression test legacy, cùng toàn bộ 12 tương tác UI thực tế, legacy Empty state ở `ALL`/`WEEK`/`DAY`, legacy non-overwrite và 8/8 ảnh UI trên Emulator.)_
- [x] Thay đổi quyền, Rules và cách ly người dùng có bằng chứng allow/deny phù hợp. _(`emulator-smoke.mjs` đạt 10/10, `FirestoreTimetableInstrumentedTest` kiểm chứng chặn `another-uid`, và đăng xuất/đăng nhập `b@abc.cc` trên UI không thấy dữ liệu của `a@abc.cc`.)_
- [x] Config local, secret, thông tin xác thực và build output nằm ngoài commit. _(Đã kiểm tra không commit `local.properties`, `google-services.json`, `hs_err_pid30008.log`, `replay_pid30008.log`, `how e160650`, `.kotlin/`, `build/`.)_
- [x] Thay đổi nằm đúng phạm vi. Contract, migration và rollback được ghi khi áp dụng. _(Chỉ nằm trong `feature/academic/` và `docs/reports/pr-evidence/`.)_
