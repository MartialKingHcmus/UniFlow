## Phạm vi

- **Feature ID hoặc mốc Foundation:**
  - **F1.02** – Timetable Management (`P0`, Màn hình 1.2)
  - **F1.07** – Schedule Conflict Detection (`P0`, Màn hình 1.2)
  - Không bao gồm `F1.03` OCR (`P1`), `F1.01`, `F1.04`, `F1.05`, `F1.11` hay các tính năng ngoài `P0`.
- **Thay đổi chính và tiêu chí nghiệm thu:**
  - Domain & UseCase: `ClassSession`, `ClassSessionDraft`, `TimetableRepository`, `DetectScheduleConflict` (lặp hằng tuần, học một lần, khoảng ngày hiệu lực, biên timezone/midnight, kề giờ không trùng, loại trừ self-conflict khi sửa theo `editingId`, đối chiếu cả bản ghi `LegacyClassInterval`).
  - Data & Firestore persistence: `FirestoreClassSessionMapper`, `FirestoreTimetableRepository` (đọc/ghi `users/{uid}/events/{eventId}` với `type == "CLASS"`, `Mutex` nội bộ + đọc `Source.SERVER` trước khi ghi, ánh xạ `FirebaseFirestoreException`, đọc an toàn bản ghi legacy/thiếu trường/giá trị `null`/`weekday` lỗi mà không ghi đè ngược lên server).
  - UI & ViewModel (`TimetableViewModel`, `TimetableScreen`, `AcademicNavGraph`): lọc xem `Tất cả` (`ALL`) / `Theo tuần` (`WEEK` + dải 7 ngày) / `Theo ngày` (`DAY` + nhảy ngày `yyyy-MM-dd`), `ClassDetailDialog` & `LegacyDetailDialog`, form tạo/sửa (`SessionEditor`) có selector Học kỳ/Môn học từ TV4, switch lặp hằng tuần tự đồng bộ thứ, validation inline, cảnh báo trùng lịch kèm khóa nút Lưu, xác nhận Xóa, Loading/Empty/Error + Retry, Làm mới, gắn scope `"timetable:$uid"` theo `AuthState.SignedIn`.
  - Unit tests: **43** `@Test` cho `feature/academic` (`TimetableTest` 18, `FirestoreClassSessionMapperTest` 12, `TimetableViewModelTest` 13).
  - Tài liệu & minh chứng: [TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md) và cập nhật mục `#tv1` trong [docs/reports/pr-evidence/index.html#tv1](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/index.html#tv1).
- **File/package dùng chung và bên bị ảnh hưởng:**
  - Chỉ chỉnh sửa trong `android/app/src/{main,test,androidTest}/java/vn/hcmus/uniflow/feature/academic/` và `docs/reports/pr-evidence/` (`index.html#tv1`, `TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md`, `TV1_TIMETABLE_PR_BODY.md`).
  - **Không sửa** `core/`, `navigation/`, `MainActivity.kt`, `firebase/firestore.rules`, `android/app/build.gradle.kts`, `android/gradle/libs.versions.toml`, `android/gradle.properties` hay code của TV2–TV5.
- **Thay đổi schema, contract hoặc API:**
  - Tuân thủ contract `CLASS` event hiện hành trong [docs/schema/events-and-deadlines.md](https://github.com/MartialKingHcmus/UniFlow/blob/develop/docs/schema/events-and-deadlines.md) (`type`, `title`, `startAt`, `endAt`, `timezone`, `temporalKind = "INTERVAL"`, `sourceType = "TIMETABLE"`, `sourceId`, `semesterId`, `courseId`, `weekday`, `startMinute`, `endMinute`, `room`, `effectiveFrom`, `effectiveUntil`, `repeatsWeekly`, `createdAt`, `updatedAt`).
  - Không đổi `Shared Repository` hay public API của TV2–TV5; sử dụng read-only `SemesterRepository` và `CourseRepository` (TV4).
- **Ảnh hưởng bảo mật, quyền truy cập hoặc cấu hình môi trường:**
  - `firebase/firestore.rules` không đổi (`owner(uid)` + `validEvent()` giữ nguyên); tách `validClassEvent` sang PR Rules riêng theo A05 ([docs/development/FOUNDATION_ROADMAP_A04_A05_A06.md](https://github.com/MartialKingHcmus/UniFlow/blob/develop/docs/development/FOUNDATION_ROADMAP_A04_A05_A06.md)).
  - `FirestoreTimetableRepository` kiểm tra `auth.currentUid() == uid` trước/sau đọc server và đóng listener khi lệch UID.
  - Không commit secret, `android/local.properties`, `android/app/src/debug/google-services.json`, crash logs hay thư mục `build/`.
- **Thay đổi dependency:** Không thêm hoặc nâng cấp dependency Gradle/Firebase nào.
- **Giới hạn đã biết:**
  1. **Conflict Detection hiện được thực hiện phía client:** `FirestoreTimetableRepository.save` dùng `Mutex` trong tiến trình + đọc `Source.SERVER` trước khi ghi, nên **không bảo đảm chống concurrent writes tuyệt đối giữa nhiều thiết bị** nếu chưa có server-side transaction hoặc Cloud Function.
  2. **A04 Session chưa hoàn thiện:** `MainActivity.kt` chưa reset `RootNavGraph` navigation state theo UID; `FirestoreCourseRepository`/`FirestoreSemesterRepository` chưa tự kiểm tra lại `auth.currentUid()`; các test phiên `S-01`..`S-10` vẫn đang mở.
  3. **A05 Rules cần tiếp tục được kiểm thử:** `validClassEvent` tách sang PR Rules riêng kèm đầy đủ test ALLOW/DENY và cập nhật đồng bộ fixture test.
  4. **A06 shared contract còn phụ thuộc các thành viên:** Cần đồng bộ `CourseRef`/`SemesterRef` (`TV4`), `AvailabilityRepository` (`TV3`), `LinkedEventRepository` (`TV5`/`TV3`), `Deadline`, và CRUD `semesters`/`courses` của `TV4` (hiện `FirestoreCourseRepository`/`FirestoreSemesterRepository` dùng `requireNotNull`, nếu document TV4 thiếu trường sẽ đưa UI về trạng thái `Error`).
  5. **Kiểm tra trùng lịch theo `semesterId`:** Hiện chỉ chặn trùng trong cùng học kỳ (và bản ghi legacy có `semesterId == null`).
  6. **Firebase Cloud chưa được kiểm thử** (chỉ chạy local `demo-uniflow` Emulator; không deploy Rules/Functions lên Cloud) và `FirebaseServices.kt:20` hardcode `10.0.2.2` nên máy thật qua USB không kết nối được Emulator cục bộ.
- **Kế hoạch tương thích, migration hoặc rollback nếu áp dụng:**
  - Tương thích ngược với document `CLASS` 5 trường (`LegacyClassInterval`) và document có trường tùy chọn bị thiếu/`null`/`weekday` sai định dạng; việc đọc **không** tự ý ghi đè bản ghi cũ. Nếu cần rollback sau merge chỉ cần revert PR này (không có migration dữ liệu hoặc thay đổi Rules).

## Cách kiểm tra và kết quả

- **Commit đã kiểm tra và môi trường:**
  - Kết quả build, unit test và lint dưới đây được thực hiện trên code snapshot `8da9bee` (Windows 10/11, Android Studio JBR `25.0.3` cho Gradle `9.6.0` / AGP `9.4.1` / Kotlin `2.2.10`, Android SDK `E:\Android\Sdk`; OpenJDK `21.0.11` cho Firebase Local Emulator `demo-uniflow`).
  - Đã xác minh qua Git (`git diff --name-status 8da9bee..987a49e`): commit `987a49e` chỉ bổ sung tài liệu và cập nhật `docs/reports/pr-evidence/index.html`, và commit tài liệu sau `987a49e` chỉ chỉnh sửa `docs/reports/pr-evidence/TV1_TIMETABLE_PR_BODY.md` — **không thay đổi Kotlin implementation**, Gradle hay Firestore Rules.

| Check | Result |
|---|---|
| Academic unit tests | 43/43 PASS |
| Repository unit tests | 93/93 PASS |
| assembleDebug | PASS |
| assembleDebugAndroidTest | PASS |
| lintDebug | PASS, 0 errors |
| Firebase Auth/Firestore smoke | 10/10 PASS |
| Timetable instrumentation | NOT RUN |
| UI runtime | NOT VERIFIED |
| UI screenshots | 0/8 |
| Firebase Cloud | NOT TESTED |

- **Chi tiết kết quả kiểm tra trên `8da9bee`:**
  - `app-debug.apk` (`22,958,841` bytes) và `app-debug-androidTest.apk` (`608,471` bytes) build thành công.
  - `lintDebug`: `0 errors`, **11 existing warnings outside TV1** (`libs.versions.toml`: 6, `feature/career`: 4 `ModifierParameter`, `core/firebase/FirebaseServices.kt:29`: 1 `StaticFieldLeak`) và **2 TV1 lint hints** (`AutoboxingStateCreation` tại `TimetableScreen.kt:97, 582`).
  - Báo cáo đầy đủ 19 mục: [TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md).

### Phân biệt kiểm thử Rules smoke và Timetable instrumentation

- **Firebase Auth/Firestore Emulator smoke `10/10 PASS`** (`node firebase/tests/emulator-smoke.mjs` trên `demo-uniflow`) chỉ xác minh Rules cơ bản và Emulator setup.
- Nó **KHÔNG thay thế** `FirestoreTimetableInstrumentedTest`.
- PR này **không tuyên bố Timetable instrumentation đã PASS** — trạng thái `FirestoreTimetableInstrumentedTest` hiện tại là **`NOT RUN`**.

### Hạn chế môi trường Emulator

- Intel Iris Xe hiện sử dụng Vulkan `1.2.190`.
- Mức yêu cầu của Emulator graphics path là Vulkan `1.3.240`.
- Emulator fallback sang Lavapipe/SwiftShader.
- Có lỗi `Failed to load opengl32sw`.
- AVD `Medium_Phone` (`android-36/google_apis_playstore/x86_64`) yêu cầu `2,560 MB` RAM.
- Virtual commit còn trống (`2.23–2.57 GB / 32.77 GB`) không đủ để khởi động Emulator ổn định.

Đây là giới hạn môi trường kiểm thử cục bộ, không phải kết quả xác nhận source code có lỗi.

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

## Minh chứng

- **Bằng chứng hiện có:** Đã cập nhật mục `TV1` tại [docs/reports/pr-evidence/index.html#tv1](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/index.html#tv1) và chi tiết 19 mục tại [TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md](https://github.com/MartialKingHcmus/UniFlow/blob/feature/tv1-timetable-conflict-p0/docs/reports/pr-evidence/TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md).
- **Trạng thái ảnh UI:** `NOT VERIFIED (0/8)` — chưa có ảnh mới trong `docs/reports/pr-evidence/images/tv1/`; không tái sử dụng ảnh cũ ngày `03/12/2026` và không dùng mockup thay thế.
- **Đề xuất:** Mở ở trạng thái **Draft PR** để review trước mã nguồn, unit tests và CI; bổ sung kết quả `FirestoreTimetableInstrumentedTest` + 8 ảnh chụp thực tế trước khi chuyển sang Ready for review ([docs/development/PR_UI_EVIDENCE.md](https://github.com/MartialKingHcmus/UniFlow/blob/develop/docs/development/PR_UI_EVIDENCE.md)).

## Review

- **Peer reviewer độc lập (khác tác giả):** Đề xuất thành viên nhóm (TV2–TV5) review độc lập sau khi có đủ runtime evidence.
- **Tech Lead nếu đổi shared core hoặc hạ tầng:** Không đổi shared core/Rules trong PR này; vẫn cần Tech Lead duyệt ranh giới A04/A05/A06 và quy tắc trùng lịch cùng `semesterId`.
- **Producer và các consumer bị ảnh hưởng nếu đổi contract:** TV4 (Hoàng — producer `semesters`/`courses`) và TV3 (Nam — consumer tương lai qua `AvailabilityRepository`) xác nhận giữ nguyên contract đọc hiện hành.

## Checklist

- [ ] Kiểm tra phù hợp với loại PR đã đạt trên commit đã nêu. *(Mới đạt `testDebugUnitTest` 93/93, `assembleDebug`, `assembleDebugAndroidTest`, `lintDebug` và Rules smoke 10/10; còn thiếu `FirestoreTimetableInstrumentedTest` và kiểm tra UI runtime trên Emulator.)*
- [ ] Tiêu chí nghiệm thu, UI state và edge case áp dụng đã được kiểm tra. *(Đã kiểm tra qua 43 unit test TV1; chưa nghiệm thu runtime 12 tương tác UI và 8 ảnh.)*
- [ ] Thay đổi quyền, Rules và cách ly người dùng có bằng chứng allow/deny phù hợp. *(`emulator-smoke.mjs` đạt 10/10 trên `demo-uniflow`; cách ly A/B trên UI và `FirestoreTimetableInstrumentedTest` chưa chạy.)*
- [x] Config local, secret, thông tin xác thực và build output nằm ngoài commit. *(Đã kiểm tra không commit `local.properties`, `google-services.json`, `hs_err_pid30008.log`, `.kotlin/`, `build/`.)*
- [x] Thay đổi nằm đúng phạm vi. Contract, migration và rollback được ghi khi áp dụng. *(Chỉ nằm trong `feature/academic/` và `docs/reports/pr-evidence/`.)*
- [ ] Minh chứng và tài liệu đủ để reviewer lặp lại kiểm tra. *(Đã có báo cáo 19 mục và lệnh tái lập; còn thiếu 8 ảnh PNG runtime trong `docs/reports/pr-evidence/images/tv1/`.)*
- [ ] Đã có review theo quy trình trong `docs/development/GIT_WORKFLOW.md`. *(Đang chờ peer review độc lập trên Draft PR.)*
