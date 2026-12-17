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
- **Candidate mã nguồn & instrumentation đã kiểm chứng:** `37f6f54373ec4bb4cbb29db6862aefc15013f7db` (`37f6f54` — `test(academic): harden timetable emulator instrumentation test`)
- **Commit trước khi đồng bộ minh chứng lần này:** `37f6f54` (kế sau `68bed73` trên `origin/feature/tv1-timetable-conflict-p0`); commit tài liệu/ảnh minh chứng hiện tại (`docs(academic): add verified timetable instrumentation and UI evidence`) nằm ngay trên `37f6f54`, không sửa mã Kotlin hay Rules nên toàn bộ kết quả build, unit test (`113/113`), lint (`0 errors`), instrumentation (`1/1 PASS`) và 8 ảnh UI giữ nguyên hiệu lực.
- **Danh sách đầy đủ các commit mới trên local kể từ `origin/feature/tv1-timetable-conflict-p0` (`68bed73`) (chưa push):**
  1. `37f6f54` — `test(academic): harden timetable emulator instrumentation test`
  2. *(Commit tài liệu & ảnh hiện tại)* — `docs(academic): add verified timetable instrumentation and UI evidence`
- **Chuỗi 7 commit mới kể từ `2a135ca` (ban đầu mở PR #19):** `e160650`, `96f3b9e`, `f338c5a`, `6060633`, `68bed73`, `37f6f54`, và commit minh chứng hiện tại.
- **Ahead / behind (so với remote sau `git fetch origin`):**
  - So với `origin/feature/tv1-timetable-conflict-p0` (`68bed73`): `0` behind, `1` ahead tại `37f6f54` (`0` behind, `2` ahead sau commit tài liệu/ảnh hiện tại).
  - So với `origin/develop` (`e3d851e`): `0` behind, `15` ahead tại `37f6f54` (`0` behind, `16` ahead sau commit tài liệu/ảnh hiện tại).
- **Working tree:** Sau khi commit tài liệu/ảnh, chỉ còn các file untracked/gitignored cục bộ:
  - Untracked: `android/.kotlin/`, `android/hs_err_pid30008.log`, `android/replay_pid30008.log`, `"how e160650"` (tuyệt đối không stage/commit).
  - Gitignored cục bộ: `android/local.properties`, `android/app/src/debug/google-services.json`, `build/`.
- **Bảo toàn nhánh/lịch sử:** `83ac1b4`..`37f6f54` không bị amend/rebase; `feature/tv1-academic` (`d77bbf0`), `backup/tv1-academic-before-split-20261214` (`d77bbf0`), `develop` (`e3d851e`), `main` (`2bbe67f`) và `stash@{0}` đều nguyên vẹn.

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
| Unit tests | `113/113 PASS` (`0` fail, `0` error, `0` skip trên `37f6f54`) |
| Academic tests | `63/63 PASS` (`TimetableTest` `18`, `FirestoreClassSessionMapperTest` `12`, `TimetableViewModelTest` `13`, `TimetableDisplayStateTest` `20`) |
| Lint | `PASS` (`0` errors, `11` preexisting warnings outside TV1, `2` preexisting TV1 hints `AutoboxingStateCreation` tại `TimetableScreen.kt:221, 694`) |
| Assemble Debug | `PASS` (`app-debug.apk`: `23,093,076` bytes; `app-debug-androidTest.apk`: `620,916` bytes) |
| Site verification | `PASS` (`python -X utf8 scripts/verify_site.py`, `git diff --check`) |
| Instrumentation | `PASS` (`1/1 PASS` — `FirestoreTimetableInstrumentedTest` đạt `OK (1 test)` trong `18.354s` trên `Medium_Phone` + `demo-uniflow`; `emulator-smoke.mjs` đạt `10/10 PASS`) |
| UI runtime | `VERIFIED` (đủ 12 tương tác UI, legacy-only Empty state ở `ALL`/`WEEK`/`DAY`, non-overwrite qua REST `GET`, persistence sau `am force-stop`, cách ly UID `a@abc.cc`/`b@abc.cc`) |
| Screenshots | `8/8` (`docs/reports/pr-evidence/images/tv1/*.png`) |
| Firebase Cloud | `NOT TESTED` |

---

### D. Documentation

| File | Trạng thái | Tóm tắt cập nhật |
|---|---|---|
| [TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md](../TV1_F1_02_F1_07_IMPLEMENTATION_REPORT.md) | Đã đồng bộ | Cập nhật candidate `37f6f54`, lịch sử commit, 12 hàng UI `VERIFIED`, `FirestoreTimetableInstrumentedTest: 1/1 PASS (18.354s)`, link 8 ảnh PNG và lệnh PowerShell REST legacy seeding |
| [TV1_TIMETABLE_PR_BODY.md](../TV1_TIMETABLE_PR_BODY.md) | Đã đồng bộ | Cập nhật bảng kiểm chứng (`1/1 PASS`, `VERIFIED`, `8/8`, `Firebase Cloud: NOT TESTED`), link 8 ảnh PNG đầy đủ URL GitHub, và bổ sung Bước 3b tạo & xóa dữ liệu legacy cho reviewer |
| [index.html#tv1](../index.html#tv1) | Đã đồng bộ | Cập nhật `<section id="tv1">` (không chạm TV2–TV5 hay CSS) với tóm tắt verified trên `37f6f54` và đủ 8 thẻ ảnh thật trong `images/tv1/` |
| [PR19_PRE_PUSH_REVIEW.md](PR19_PRE_PUSH_REVIEW.md) | Đã đồng bộ | Đồng bộ `37f6f54`, `113/113`, `63/63`, `1/1 PASS (18.354s)`, `VERIFIED`, `8/8` và gỡ các blocker runtime đã hoàn tất |

*Ghi chú kiểm tra phạm vi tài liệu:* Đã kiểm tra `index.html` ở repo root (là trang Developer Handbook, không có `id="tv1"` và không chứa số liệu PR #19) nên giữ nguyên; file nháp `build/tv1-p0/phase-01-timetable/IMPLEMENTATION_REPORT.md` bị `.gitignore` bỏ qua và được thay thế bởi bản tracked ở `docs/reports/pr-evidence/`.

---

### E. Remaining blockers

**Toàn bộ 3 blocker runtime từ `CHANGES_REQUESTED` của `huynhan2807` đã được xử lý và xác minh cục bộ:**
- `FirestoreTimetableInstrumentedTest` đã đạt `1/1 PASS (18.354s)` trên `Medium_Phone` + `demo-uniflow`.
- Đã hoàn tất 12 tương tác UI, legacy Empty state (`ALL`/`WEEK`/`DAY`), legacy non-overwrite, cách ly A/B và 8 ảnh thật tại `docs/reports/pr-evidence/images/tv1/` + `docs/reports/pr-evidence/index.html#tv1`.
- Đã bổ sung hướng dẫn PowerShell REST seed & cleanup legacy trong `TV1_TIMETABLE_PR_BODY.md` (Bước 3b).

**Các bước còn lại (thuộc Bước 4 — chỉ thực hiện sau khi Tech Lead duyệt):**
1. Push `37f6f54` và commit minh chứng hiện tại lên `origin/feature/tv1-timetable-conflict-p0`.
2. Cập nhật mô tả PR #19 trên GitHub theo `TV1_TIMETABLE_PR_BODY.md` và chuyển PR từ Draft sang Ready để `huynhan2807` review lại và Approve.
3. **Phụ thuộc nền dùng chung & giới hạn giữ nguyên (không thay đổi phạm vi PR):** `Firebase Cloud` giữ `NOT TESTED`; `Mutex` client-side không chống concurrent writes đa thiết bị; A04 Auth/Session, A05 `validClassEvent` Rules và A06 shared contracts/TV4 CRUD giải quyết ở giai đoạn integration riêng.

---

### F. Final decision

**`READY FOR PUSH – Code, docs và local verification đạt.`**

*(Đã sẵn sàng để Tech Lead cho phép push `37f6f54` và commit minh chứng hiện tại lên `origin/feature/tv1-timetable-conflict-p0`, cập nhật mô tả PR #19 và chuyển từ Draft sang Ready for review cho `huynhan2807` review lại. `Firebase Cloud` giữ nguyên `NOT TESTED`.)*
