# TV1 PR #19 Pre-Push Review Report

- **Project:** UniFlow
- **Pull Request:** #19 (`MartialKingHcmus/UniFlow`)
- **Feature:** F1.02 Timetable Management + F1.07 Schedule Conflict Detection (`P0`)
- **Reviewer / Author Session:** TV1 Pre-push Review, Documentation Sync & Final Validation

---

### A. Git status

- **Branch:** `feature/tv1-timetable-conflict-p0`
- **Worktree:** `D:\UniFlow\build\tv1-timetable-worktree` *(repo gốc `D:\UniFlow` trên `feature/tv1-academic` @ `d77bbf0` giữ nguyên)*
- **Base:** `develop` (`e3d851e5ca760bc1ba96aecc0eeadda10d092576`)
- **Initial HEAD (đầu task):** `e1606502320aca361b8371f551067b513543f0fd` (`e160650`)
- **Code fix commit mới:** `96f3b9eee2cc522c1b348aa9516c958f3ab3ae4d` (`96f3b9e` — `fix(academic): align timetable day counts with visible schedules`)
- **Final HEAD (đối chiếu sau `git fetch origin`):** `60606334144cc5351cc08f288c167b11724a2dcb` (`6060633`) *(bản cập nhật metadata Git này được commit ngay phía trên `6060633`, không sửa mã Android/Kotlin/Rules; kiểm tra tip mới nhất bằng `git log -1`)*.
- **Danh sách đầy đủ 4 commit mới đã tạo trước khi đồng bộ báo cáo này (chưa push):**
  1. `e160650` — `fix(academic): handle legacy-only timetable empty states` *(giữ nguyên)*
  2. `96f3b9e` — `fix(academic): align timetable day counts with visible schedules`
  3. `f338c5a` — `docs(academic): sync timetable verification results`
  4. `6060633` — `docs(academic): remove trailing whitespace in pre-push review`
- **Ahead / behind (tại `6060633` sau `git fetch origin`):**
  - So với `origin/feature/tv1-timetable-conflict-p0` (`2a135ca`): `0` behind, `4` ahead (`e160650`, `96f3b9e`, `f338c5a`, `6060633`; +1 commit đồng bộ metadata Git này → `0` behind, `5` ahead).
  - So với `origin/develop` (`e3d851e`): `0` behind, `13` ahead (+1 commit đồng bộ metadata Git này → `0` behind, `14` ahead).
- **Working tree:** Không có thay đổi tracked nào chưa commit.
  - Untracked (`git status --short`): `android/.kotlin/`, `android/hs_err_pid30008.log`, `android/replay_pid30008.log`, `"how e160650"` (tuyệt đối không stage/commit).
  - Gitignored cục bộ: `android/local.properties`, `android/app/src/debug/google-services.json`, `build/`.
- **Bảo toàn nhánh/lịch sử:** `e160650` và toàn bộ commit cũ không bị amend; `feature/tv1-academic` (`d77bbf0`), `backup/tv1-academic-before-split-20261214` (`d77bbf0`), `develop` (`e3d851e`), `main` (`2bbe67f`) và `stash@{0}` đều nguyên vẹn.

---

### B. Code review

- **Root cause đã xác nhận (ở `2a135ca` trước `e160650`):**
  - `TimetableScreen.kt` tính `visibleLegacy` sau khối `when (viewMode)`, trong khi 3 nhánh `ALL`, `WEEK`, `DAY` chỉ kiểm tra danh sách `CLASS` quản lý có rỗng hay không. Khi không có `CLASS` nhưng có `LegacyClassInterval` hợp lệ theo bộ lọc, màn hình đồng thời hiển thị thông báo rỗng và mục `"Lịch cũ · chỉ xem"`.
- **Các file mã nguồn đã kiểm tra trực tiếp:**
  - [DetectScheduleConflict.kt](../../../../android/app/src/main/java/vn/hcmus/uniflow/feature/academic/domain/usecase/DetectScheduleConflict.kt)
  - [TimetableScreen.kt](../../../../android/app/src/main/java/vn/hcmus/uniflow/feature/academic/ui/timetable/TimetableScreen.kt)
  - [TimetableViewModel.kt](../../../../android/app/src/main/java/vn/hcmus/uniflow/feature/academic/ui/timetable/TimetableViewModel.kt)
  - [TimetableTest.kt](../../../../android/app/src/test/java/vn/hcmus/uniflow/feature/academic/TimetableTest.kt)
  - [TimetableViewModelTest.kt](../../../../android/app/src/test/java/vn/hcmus/uniflow/feature/academic/TimetableViewModelTest.kt)
  - [TimetableDisplayStateTest.kt](../../../../android/app/src/test/java/vn/hcmus/uniflow/feature/academic/TimetableDisplayStateTest.kt)
- **Đánh giá logic ALL / WEEK / DAY (`e160650` + `96f3b9e`):**
  - `buildTimetableDisplayState(...)` lọc `visibleLegacy` dùng chung trước: `distinctBy { it.id }`, kiểm tra `endEpochMs > startEpochMs`, `isKnownTimezone(timezone)`, phạm vi học kỳ (`selectedSemesterId == null || semesterId == null || semesterId == selectedSemesterId`), và điều kiện thời gian riêng theo từng chế độ (`ALL` theo `legacyOccursOnWeekday`, `WEEK` theo 7 ngày `legacyOccursOn`, `DAY` theo `anchorDate`).
  - `TimetableContent` dùng `remember(state.timetable.classes, state.timetable.legacy, term, viewMode, anchorDate, filterWeekday)` nên không giữ stale state khi chuyển học kỳ, chuyển tuần, chuyển ngày hay chuyển `ALL → WEEK → DAY` và quay lại.
  - Khi `classes` (hoặc `byDay`/`dayList`) rỗng nhưng `visibleLegacy` không rỗng, `emptyMessage == null` ở cả 3 chế độ. Khi cả hai rỗng thì thông báo Empty hiển thị đúng theo bộ lọc hiện tại.
- **Legacy compatibility:**
  - `DetectScheduleConflict.legacyOccursOnWeekday` dùng `endEpochMs - 1L` nên ca kết thúc đúng `00:00` thuộc ngày trước, ca bắt đầu `00:00` thuộc ngày hôm sau, ca xuyên nửa đêm thuộc cả 2 ngày và lặp tối đa 7 vòng cho khoảng nhiều ngày mà không suy diễn lặp hằng tuần.
  - Thẻ legacy giữ nguyên chế độ chỉ xem (`LegacyDetailDialog`), không cho chỉnh sửa/xóa, không tự ghi đè dữ liệu.
- **Badge count decision (Phase B → Trường hợp A):**
  - Trên UI chế độ `WEEK`, mỗi chip ngày (`T2 14`, ...) bấm vào sẽ chuyển trực tiếp sang `DAY` view của ngày đó — nơi hiển thị cả `CLASS` quản lý lẫn `LegacyClassInterval`.
  - Vì vậy, chọn **Trường hợp A (Tổng số lịch hiển thị trong ngày = `CLASS` + `LegacyClassInterval` hợp lệ)**: bổ sung `weekLegacyByDay` và `dayScheduleCount(day)` trong `TimetableDisplayState`, thêm `.distinctBy { it.id }` cho `semesterClasses`, và cập nhật chip sang `display.dayScheduleCount(day)` để con số trên chip khớp chính xác danh sách thực tế khi mở `DAY`.
- **Hai bug nhỏ phát hiện thêm trong Phase A & đã sửa ở `96f3b9e`:**
  1. `DetectScheduleConflict.legacyOccursOn` trước đây chưa chặn `!isKnownTimezone(timezone)` (dẫn đến fallback sang UTC thay vì trả `false` như `legacyOccursOnWeekday`). Đã bổ sung `!isKnownTimezone(timezone)` trong `legacyOccursOn`.
  2. Trong chế độ `DAY`, khi người dùng gõ ngày không hợp lệ (ví dụ `2026-02-30`), phần `CLASS` ẩn đi để hiện lỗi `"Ngày lọc không hợp lệ"` nhưng phần legacy bên dưới trước đây vẫn hiển thị theo `anchorDate` cũ. Đã dùng `dayDateInputInvalid` để ẩn phần legacy đồng bộ khi ô nhập ngày bị lỗi.
- **Regression tests (`TimetableDisplayStateTest.kt`):** `20/20` unit test (`12` test từ `e160650` cho Empty state/filter/duplicate/null semester/invalid legacy/chuyển tuần ngày + `8` test từ `96f3b9e` cho badge `dayScheduleCount`, khớp tổng `WEEK` vs `DAY`, biên `00:00` và timezone).

---

### C. Verification

| Check | Result |
|---|---|
| Unit tests | `113/113 PASS` (`0` fail, `0` error, `0` skip trên `96f3b9e`) |
| Academic tests | `63/63 PASS` (`TimetableTest` `18`, `FirestoreClassSessionMapperTest` `12`, `TimetableViewModelTest` `13`, `TimetableDisplayStateTest` `20`) |
| Lint | `PASS` (`0` errors, `11` preexisting warnings outside TV1, `2` preexisting TV1 hints `AutoboxingStateCreation` tại `TimetableScreen.kt:221, 694`) |
| Assemble Debug | `PASS` (`app-debug.apk`: `23,093,076` bytes; `app-debug-androidTest.apk`: `608,471` bytes) |
| Site verification | `PASS` (`python -X utf8 scripts/verify_site.py`, `git diff --check`) |
| Instrumentation | `NOT RUN` (`FirestoreTimetableInstrumentedTest`; Firebase smoke `10/10 PASS` trước đó chỉ xác minh Rules & setup Emulator, không thay thế instrumentation) |
| UI runtime | `NOT VERIFIED` |
| Screenshots | `0/8` |
| Firebase Cloud | `NOT TESTED` |

---

### D. Documentation

| File | Trạng thái | Tóm tắt cập nhật |
|---|---|---|
| [TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md](../TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md) | Đã đồng bộ | Cập nhật candidate `96f3b9e`, lịch sử commit, mô tả sửa Empty state + badge `WEEK`, số test `63/63` & `113/113`, kích thước APK mới, dòng lint hint `221, 694`, và trạng thái `PR #19` |
| [TV1_TIMETABLE_PR_BODY.md](../TV1_TIMETABLE_PR_BODY.md) | Đã đồng bộ | Chuẩn hóa 10 mục theo §5.2 (`Summary` → `Acceptance checklist`), giữ bảng verification 12 dòng (`63/63`, `113/113`), giải thích Vulkan `1.2.190` / `2,560 MB` RAM, tách rõ Rules smoke ≠ `FirestoreTimetableInstrumentedTest`, toàn bộ URL GitHub đầy đủ, hướng dẫn PowerShell 2 terminal |
| [index.html#tv1](../index.html#tv1) | Đã đồng bộ | Cập nhật riêng `<section id="tv1">` (không chạm thành viên khác hay CSS) với SHA `e160650` + `96f3b9e`, `113/113` (`63/63` TV1), APK/lint mới nhất, link đến Pre-push Review và kế hoạch 8 ảnh |
| [PR19_PRE_PUSH_REVIEW.md](PR19_PRE_PUSH_REVIEW.md) | Tạo mới | Báo cáo Pre-push Review chính thức theo §8 |

*Ghi chú kiểm tra phạm vi tài liệu:* Đã kiểm tra `index.html` ở repo root (là trang Developer Handbook, không có `id="tv1"` và không chứa số liệu PR #19) nên giữ nguyên; file nháp `build/tv1-p0/phase-01-timetable/IMPLEMENTATION_REPORT.md` bị `.gitignore` bỏ qua và được thay thế bởi bản tracked ở `docs/reports/pr-evidence/`.

---

### E. Remaining blockers

**Blocker trước khi MERGE PR #19 (không chặn việc PUSH code + docs lên nhánh PR):**
1. **Cập nhật mô tả PR #19 trên GitHub Web:** Mô tả hiện tại trên PR #19 vẫn còn là template rỗng và PR đang để `draft = false` — cần dán nội dung từ `TV1_TIMETABLE_PR_BODY.md` và chuyển về Draft PR trong lúc chờ bằng chứng runtime.
2. **Runtime acceptance bắt buộc từ review của `huynhan2807`:**
   - Chạy `FirestoreTimetableInstrumentedTest` trên Emulator `demo-uniflow`.
   - Kiểm chứng UI thực tế (12 tương tác, Empty state với legacy-only, legacy non-overwrite, cách ly A/B) và chụp đủ `8` ảnh PNG vào `docs/reports/pr-evidence/images/tv1/` + cập nhật `docs/reports/pr-evidence/index.html#tv1`.
   - Cần giải phóng bộ nhớ máy chủ (tối thiểu `5–6 GB` virtual commit trống) để boot `Medium_Phone` (`android-36`, yêu cầu `2,560 MB` RAM trên SwiftShader/Lavapipe).
3. **Peer re-review:** `huynhan2807` kiểm tra lại và bỏ trạng thái `CHANGES_REQUESTED` sau khi có minh chứng runtime.
4. **Phụ thuộc nền dùng chung (đã ghi nhận, xử lý ở giai đoạn integration/PR riêng):** A04 Auth/Session, A05 `validClassEvent` Rules, A06 shared contracts/TV4 CRUD, và concurrent writes đa thiết bị.

---

### F. Final decision

**`READY FOR PUSH – Code, docs và local verification đạt.`**

*(Đã sẵn sàng để Tech Lead cho phép push chuỗi commit mới (`e160650`, `96f3b9e`, `f338c5a`, `6060633` và commit cập nhật metadata Git này) lên `origin/feature/tv1-timetable-conflict-p0`, sau đó cập nhật mô tả PR #19. Chưa chuyển sang Ready-to-merge cho tới khi bổ sung `FirestoreTimetableInstrumentedTest` + 8 ảnh UI thực tế.)*
