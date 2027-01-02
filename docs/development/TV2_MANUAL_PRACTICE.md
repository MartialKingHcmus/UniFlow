# TV2 Feature 09 – Phiên luyện kiến thức thủ công (local)

**LOCAL_IMPLEMENTED (phiên cục bộ sau khi mở môn học trong bản emulator) / INTEGRATION_PENDING (persistence, nguồn, bridge TV1, AI draft) / CLOUD_PENDING.** Không tuyên bố hoàn thành nghiệp vụ 09 hoặc nghiệm thu Foundation.

Đặc tả: [09 – Quiz & Knowledge Gap](../../members/tv2-learning.html#uf-09), [SCHEMA_V2](../schema/SCHEMA_V2.md), [DoR](DEFINITION_OF_READY.md), [DoD](DEFINITION_OF_DONE.md). Chọn lát cắt local theo DoR, không merge toàn bộ nhánh mock lịch sử `feature/tv2-an-quiz-flashcards-progress` (HEAD `7b1d386`); tái sử dụng ý tưởng chấm lựa chọn/thẻ ôn, triển khai luồng theo schema/thuật toán V2 và ghi rõ các giới hạn. Không thêm collection, repository lưu giả hay API mới.

## Phạm vi và thao tác

- Trong APK debug emulator, từ **Học tập → chọn môn học → Luyện kiến thức (phiên cục bộ)**. Route chỉ được đăng ký khi `BuildConfig.USE_FIREBASE_EMULATORS` đúng; không mở tính năng lưu dữ liệu chưa được duyệt cho Cloud/release.
- Dùng UID hiện tại và ID môn học canonical từ CourseRepository TV4 hiện hữu; route kiểm tra môn đang có trong kết quả đọc theo UID. Course loading/empty/error hoặc quyền không xác định phải chặn mở phiên. Không nhân bản Course ID hay sửa dữ liệu TV4.
- Tạo bộ câu hỏi thủ công (2–4 lựa chọn khác nhau, một lựa chọn đúng, chủ đề và giải thích), kiểm tra danh sách trước khi nhấn **Duyệt và bắt đầu**. Tối đa 30 câu/30 lượt trong một phiên; bộ câu hỏi không thay đổi sau khi duyệt để giữ kết quả nhất quán. Không gọi AI.
- Làm bài, đánh dấu xem lại, chuyển câu, nộp, xem đáp án/lời giải và điểm từng lượt trong phiên. Câu bỏ trống không được điểm, không tạo mẫu phân tích topic. Nộp lặp không tạo thêm lượt; chỉ bắt đầu lượt mới bằng luyện lại.
- Knowledge Gap: nhóm topic không phân biệt hoa/thường, không gọi AI. Theo đặc tả 09, tối thiểu 3 lượt trả lời, trọng số `0.5^(daysAgo/14)`, ngưỡng <55% yếu, <80% đang tiến bộ, còn lại vững; phân biệt thiếu mẫu với yếu. Guard `minSamples >= 1`, finite positive `halfLifeDays`, positive finite `wSum`; tương lai clamp 0 ngày, báo thiếu dữ liệu nếu guard không đạt. Hiển thị số lượt trả lời và tỷ lệ có trọng số đã làm tròn; phân loại theo tỷ lệ chưa làm tròn. Chỉ luyện tập trong phiên, không coi các lượt lặp là bằng chứng thành thạo toàn môn.
- Chọn chủ đề yếu để luyện riêng, hoặc luyện lại toàn bộ; thẻ ôn tự sinh từ câu chưa đúng/bỏ trống, không trùng ID trong phiên. Lật thẻ và chọn Cần ôn (1 ngày) / Đã nhớ (3 ngày lần đầu, tăng gấp đôi tối đa 30 ngày cho lần ôn đến hạn sau đó). Đây là gợi ý local đơn giản, không phải lịch hệ thống, notification, scheduler, hay thư viện SRS production. Không thể ghi lịch ôn TV1 từ PR này.
- Dữ liệu **chỉ trong bộ nhớ của màn hình**, không ghi SavedStateHandle, Firestore, DataStore, disk, Edge, Study Pack hoặc lịch sử dùng chung; không đồng bộ và mất khi rời màn hình/đổi tài khoản/khởi động lại. Xác nhận trước khi rời phiên có dữ liệu; UID được kiểm tra khi đọc/mutate và instance hủy khi thoát, không tái sống theo UID cũ. Sau khi môn học được load, tạo câu, làm bài, chấm, gap và thẻ không gọi mạng.

## Xử lý Request Changes TV1 trên #58

Tại HEAD trước `033d37e`, dock RootNavGraph có thể navigate/popUpTo mà không qua BackHandler của phiên, làm mất nháp/lượt làm của người học. Fix `7508b074a167ddd9e85a7ae6292f37032d5a9c7b` chỉ ẩn dock tại exact destination `MANUAL_PRACTICE_ROUTE` (kể cả tab Learning đang chọn), dùng safe drawing inset cho màn hình khi không có dock, giữ nguyên hành vi xác nhận rời và SessionScope/UID invalidation. Các route khác luôn dùng dock như trước; không lưu state qua điều hướng/không thêm persistence. Regression MainActivity kiểm đủ 5 tag absent ở builder/player, cancel giữ câu/nháp/đáp án/mark, confirm trả về library với đủ 5 tag và re-entry trống; đổi tài khoản vẫn cách ly. Ảnh mới thay bằng đúng APK fixed SHA.
## Giới hạn / gate còn lại

- Rules hiện tại default-deny `users/{uid}/quizzes`, `quizAttempts`, `flashcards` ngay với owner. Không bypass và không tự thêm Rules/schema PR này. Tiếp theo cần review ownership/payload, immutable question/version snapshot cho lịch sử, optimistic write/retry/dedup, privacy/read/write/delete, A/B và offline persistence trước khi nối Firestore thật. Không tạo storage local song song để giả đồng bộ.
- Chưa có sao lưu, lịch sử đa phiên/đa thiết bị, lưu draft/restart, nguồn PDF/version/page trong mỗi câu hỏi, hoặc preview exact source. Lời giải do chính người học nhập, không phải nguồn đã kiểm chứng. Không đưa `quizAttempts` vào feature 10.
- Chưa có AI draft/review provider; 09 manual path hoạt động độc lập. Không triển khai Gemini/Cloud, OCR, AI generation hay đổi #55 Tutor.
- `QUIZ_REVIEW` có enum trong Rules V2 Deadline nhưng chưa chốt luồng producer/consumer TV1 (02/03) tạo/upsert/dedup, identity retry, lifecycle, quyền, rollback. UI chỉ hiển thị gợi ý 60 phút; không tạo deadline thật hoặc khẳng định TV1 đã nhận.
- Cần nghiệm thu thiết bị chính API35/36 và checkpoint hosted riêng. Không lấy mock screenshot hoặc build-only thay cho nghiệm thu.

## Kiểm thử

`ManualPracticeSessionTest`: validation/edit, duyệt/immutability, answer/mark/skip, điểm, double submit, gap (no sample, min samples, recency, thresholds, invalid configuration/underflow), weak retry, thẻ/due and dedup, UID/leave, bounds.

`LearningManualPracticeInstrumentedTest`: MainActivity thật với Auth/Firestore demo local và CourseRef thật, owner and cross-UID denied persistence; nhập thủ công bốn câu, làm một lượt offline SDK, xem điểm, phân biệt A thiếu dữ liệu / B yếu, luyện lại B, xem lịch sử và gợi ý ôn từ flashcard, rời/đổi account trong app. Không cần cloud storage hoặc model. Chỉ chạy trên một AVD test được chỉ định rõ.

Lệnh build với demo fixture:

```powershell
node firebase/tests/write-demo-google-services.mjs
cd android
.\gradlew.bat --offline --no-daemon --console=plain --max-workers=2 -PlearningFilesApiUrl=http://10.0.2.2:8787 assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
```

Ở root repo sau khi cài hai APK vào thiết bị test có serial xác định:

```powershell
firebase.cmd emulators:exec --only auth,firestore --project demo-uniflow --config firebase/firebase.json "adb -s emulator-5564 shell am instrument -w -e class vn.hcmus.uniflow.feature.learning.LearningManualPracticeInstrumentedTest -e captureEvidence true vn.hcmus.uniflow.test/androidx.test.runner.AndroidJUnitRunner"
```

Dùng serial thật của AVD cô lập (ví dụ trên), không chạy mặc định trên máy người dùng. Chi tiết kết quả và ảnh thật xem [TV2 – minh chứng](../reports/pr-evidence/index.html#tv2).

## Reviewer và rollback

TV1 (Tech Lead, Auth/navigation/bridge tương lai), TV4 (Course producer) kiểm tra gate cục bộ, privacy, nguồn và hành vi; không đổi contract dùng chung. Revert PR theo Git workflow; không có migration, Cloud/data/payload cần rollback.

## Kết quả thực tế trên candidate

Runtime SHA `7508b074a167ddd9e85a7ae6292f37032d5a9c7b` từ develop `80be4382e36d3ba917c95e44d5145c53c55015d1`. Windows, Gradle 9.6.0, JDK 21.0.7, Node 24.16.0; Pixel 7 read-only AVD, serial `emulator-5564`, Android 14/API34 (chỉ bổ sung; laptop có API34/37, chưa có API35/36 chuẩn), Auth/Firestore demo local.

| Kiểm thử | Kết quả |
|---|---|
| `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` | **PASS**, 5m19s, 281/281 JVM (8 ca mới), 0 fail/error/skip. Lint 0 error, 75 warning + 1 hint, không warning thuộc file ManualPractice. |
| Đối chiếu công thức 28 ngày | Gọi trực tiếp `analyzePracticeGap` từ class Kotlin đã build cùng SHA (JDK21, Kotlin stdlib 2.2.20). Hai câu đúng cũ 28d + sai hôm nay, raw 2/3 → WEAK 33%; hai câu đúng mới + sai 28d trước, raw 2/3 → SOLID 89%; chỉ 2 mẫu → INSUFFICIENT_DATA, accuracy null. **3/3 PASS**. |
| Actual MainActivity, Auth và CourseRef thật | `LearningManualPracticeInstrumentedTest`: **OK (1 test)**, 335.776s, exit 0. A/B UID riêng, cùng course ID; owner get/set và B get cross-UID đều deny với `quizzes`, `quizAttempts`, `flashcards`. Tạo 4 câu từ form, nhập nháp chưa thêm, xác nhận Ở lại giữ nháp/câu/tên; khi đang làm, Ở lại giữ đáp án và đánh dấu; xác nhận mọi tag của cả 5 dock tabs không tồn tại trong practice, sau kết thúc dock trở lại và phiên mở lại trống. Duyệt/làm/chấm với Firestore SDK network disabled; A thiếu dữ liệu, B yếu 33%, retry riêng B đúng 3/3, B lên 67% DEVELOPING. Thẻ lật, chọn Đã nhớ → 3 ngày; explicit leave clear; đổi Auth thật sang B với draft A còn mở, B không thấy draft/bộ đề A. |
| UI evidence | 10 PNG 1080×2400 thực tế: 9 ảnh chụp root app qua Compose và 1 ảnh màn hình AVD trong lúc dialog xác nhận app đang hiện; tất cả đã kiểm tra, không có dữ liệu cá nhân hoặc lớp dialog OS. [TV2 Section evidence](../reports/pr-evidence/index.html#tv2-09-practice-builder-player). |
| Bảo mật/phạm vi | Diff Learning package, tests/docs/evidence và sửa hẹp RootNavGraph theo TV1 request: ẩn dock đúng route practice. Không đổi Rules/schema/API/dependency/Cloud. Secret-pattern scan 0; test dùng UID và câu hỏi fixture; stack Auth/Firestore cùng AVD read-only đã dừng. |

**Giới hạn thiết bị:** Trong lượt AVD này có System UI/GMS ANR trên hệ điều hành test; chọn Wait một lần trên dialog OS; không có ANR UniFlow trong log kiểm tra. Không sửa state/nội dung app ngoài test. MainActivity vẫn chạy, tất cả assertion qua Compose semantics hoàn thành và ảnh root app hợp lệ (không chứa lớp OS dialog). Đây là minh chứng supplemental API34, không xác nhận toàn bộ thiết bị/UI tương tác vật lý hoặc primary API35/36. Không có persistence/hosted acceptance; Firestore SDK disableNetwork khác tắt toàn bộ mạng thiết bị. Không sử dụng Cloud, Gemini hay lưu lịch sử.
