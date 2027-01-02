# TV2 PoC 3 – Tutor có nguồn PDF được cấp quyền

**Feature 08 – LOCAL_IMPLEMENTED (lát cắt kiểm quyền và kiểm chứng nguồn, model fixture) / INTEGRATION_PENDING (UI, history và provider) / CLOUD_PENDING.** Đây là bước tiếp nối #34 để người học về sau có thể hỏi đúng nội dung đã chọn hoặc đối chiếu bài tự giải thích với phiên bản PDF của mình. Chưa tuyên bố hoàn thành nghiệp vụ 08, 07 note promotion hoặc Foundation ACCEPTED/F7. Không thay kiến trúc Firebase Spark + Supabase private Edge, không dùng Gemini API key hoặc dữ liệu thật của người học.

- [PoC fixture #34](https://github.com/MartialKingHcmus/UniFlow/pull/34), [TV4 adapter draft #37](https://github.com/MartialKingHcmus/UniFlow/pull/37), [Schema 08](../schema/SCHEMA_V2.md) và [đặc tả TV2](../../members/tv2-learning.html#scope-update).
- [File API PoC 1](TV2_POC1_STORAGE.md) cung cấp metadata/phiên bản PDF, signed private download và lifecycle.

## Scope người học và ranh giới quyền

1. Handler local injectable `createTutorHandler` nhận `POST /v1/ai/tutor`, xác minh Bearer bằng auth adapter, lấy UID từ token. Input `docRef: {docId,versionId}`, `pageRanges: [{start,end}]`, mode `QA` hoặc `SELF_EXPLAIN`, question hoặc studentExplanation. Không tin UID, đường dẫn, hash, text hoặc metadata client gửi. Không expose Deno.serve/hosted Edge route trong PR này.
2. Dùng `createFirestoreMetadataStore` của File API để resolve đúng owner và version READY, provider SUPABASE, đúng docId/ownerUid/versionNumber/versionId, MIME PDF, size/SHA-256 & đường dẫn canonical. Chỉ hỗ trợ **owner tài liệu cá nhân** trong PoC này; không mở rộng cho grant Study Pack hoặc scope TV3/TV4. Có v2 mới không làm lệch v1 đã chọn.
3. `createTutorPdfReader` dùng signed download server-side của Storage adapter hiện có, không trả signed URL cho model/client, không forward bearer client; đọc stream có giới hạn kích thước. Kiểm header PDF, số bytes và hash từ metadata trước trích text. Kiểm lại ánh xạ/chủ sở hữu/READY/phiên bản sau đọc bytes, sau trích text, và sau model trước trả kết quả; nếu đổi quyền trong lúc xử lý thì 403, không trả draft. Timeout/cancel chặn bước tiếp theo; adapter phải tôn trọng AbortSignal để hủy I/O đang chạy. Không cache kết quả AI hay ghi history bằng Admin.
4. Chỉ đưa text của trang đã chọn (tối đa **12 trang**, range start/end, xác minh pageCount của PDF), tổng tối đa **48.000 ký tự**, prompt 4.000 ký tự, body 32 KiB, output model 64.000 ký tự và tối đa 12 citation. Giới hạn nội bộ của PoC, chưa thay policy chung. Deadline mặc định 8s, cap 15s cho toàn request; không retry model tự động. Model adapter nhận mode, docId/versionId đã lọc, prompt và text trang được chọn, không nhận UID/token/key/bytes toàn PDF.
5. QA kiểm kiểu answer; SELF_EXPLAIN kiểm 3 nhóm `correct/missing/possibleMisconception`. Citation chỉ đúng docId/versionId/trang, so khớp chuỗi trích dẫn đã chuẩn hóa với text nguồn thật; `EXCERPT_FOUND`, `EXCERPT_NOT_CONFIRMED`, `UNVERIFIED_PAGE_MISSING` giữ nguyên. `claimSupportStatus` luôn `UNREVIEWED`, kể cả adapter tự gán supported. **Trích dẫn tìm thấy không chứng minh luận điểm đúng**. Nếu không có excerpt tìm thấy, QA trả thông báo thiếu căn cứ, SELF_EXPLAIN không trả đánh giá không có căn cứ, giữ trạng thái citation và `fallbackNote` để người học mở PDF/ghi chú thủ công. Nếu không có text nguồn thì không gọi model; source/page không hợp lệ hoặc citation ngoài phạm vi bị từ chối.

### Contract đã giữ cho consumer

- 401 `UNAUTHENTICATED`, 403 `PERMISSION_DENIED` (bao gồm sai owner/provider/version hoặc bị xóa), 422 `INVALID_ARGUMENT` (range/giới hạn/sai MIME), 429 `QUOTA`, 503 `AI_UNAVAILABLE`; lỗi model/quota trả `citations: []` và top-level `fallbackNote` như #34. Không lộ exception/provider/secret/signed URL.
- Success vẫn `answer + citations` hoặc `feedback + citations`; khi không có căn cứ thêm `fallbackNote` cùng trường hiện có trong contract consumer. Không tạo mã lỗi mới, không đổi endpoint/payload hay bật Android TV4 adapter `/v1/ai/curriculum-extract` (#37 vẫn fail-closed theo mặc định). Nghiệp vụ 17 curriculum extraction tách biệt, không nằm trong PR này.
- Không đổi Firestore Rules/schema/Shared API. `tutorSessions` chưa được Rules cho phép, Notes Rules hiện không chấp nhận `fromTutorSessionId` từ Tutor. Kiểm thử actual emulator xác nhận deny. Không bypass Rules; history/revision và promote 07 phải chờ contract/Rule review.

## Kiểm thử tái lập

Từ root repo, dùng Node 22+ và Deno 2.9.10 với lockfile. Chỉ chạy project emulator `demo-uniflow` trên loopback, không có model key. Các kiểm tra này được thêm vào workflow **File API PoC CI**.

```powershell
node --test supabase/tests/poc1-files-api.test.mjs supabase/tests/learning-ai-poc3.test.mjs supabase/tests/learning-tutor-handler.test.mjs web-upload/tests/web-upload.test.mjs
deno check --cached-only --frozen --config supabase/functions/files-api/deno.json supabase/functions/files-api/index.ts supabase/functions/learning-ai/tutor-handler.mjs supabase/tests/learning-tutor-contract.mjs supabase/tests/firestore-files-api.integration.mjs
# Nếu cache Deno chưa có, dùng môi trường đã chuẩn bị dependency theo TEAM_SETUP.
firebase emulators:exec --only auth,firestore --project demo-uniflow --config firebase/firebase.json 'deno run -A --cached-only --frozen --config supabase/functions/files-api/deno.json supabase/tests/firestore-files-api.integration.mjs'
```

CI dùng Auth/Firestore thật và Storage HTTP fixture chứa **PDF thực tế**; text fixture được ràng buộc digest của bytes/tài liệu/phiên bản, model luôn là adapter deterministic. Có thể chạy thêm real private Storage bằng stack test local riêng có migration bucket theo [PoC 1](TV2_POC1_STORAGE.md). Lấy `UNIFLOW_LOCAL_STORAGE_URL` (loopback) và `UNIFLOW_LOCAL_STORAGE_SERVICE_ROLE_KEY` dùng một lần từ stack mới; không sử dụng key Cloud. Nếu máy đã có `pdfinfo` và `pdftotext` trên PATH, đặt cờ sau để chạy thêm trích text thật theo từng trang từ stdin (test adapter, không thêm dependency/không chọn thư viện production):

```powershell
$env:UNIFLOW_TUTOR_LOCAL_TEXT_TOOLS = "1"
firebase emulators:exec --only auth,firestore --project demo-uniflow --config firebase/firebase.json 'deno run -A --cached-only --frozen --config supabase/functions/files-api/deno.json supabase/tests/firestore-files-api.integration.mjs'
```

## Kết quả thực tế

Candidate `02dc1483e8df3168a9ba5c0dbfeb590af3046e2f` trên develop `4ef89285e66475fe6999ed435157e3ae1abdb352`. Windows, Node 24.16.0, Deno 2.9.10, Firebase CLI 15.39.0, JDK 21.0.7; real local Storage API v1.84.19 / Supabase CLI 2.122.1 / Docker Desktop 29.4.0 (private bucket migration), pdfinfo 26.11.0 / pdftotext 24.04.0 đã cài sẵn. Không có UI thay đổi hoặc AVD chạy ở PR này.

| Ca kiểm tra | Kết quả thực tế |
|---|---|
| Red → green #34 PoC: docRef chứa UID/path giả, source quá dài và answer không có excerpt thật | Baseline 3 regression FAIL; hiện PASS. Cancel ngoài trước đó đợi đủ timeout 5s, hiện abort ngay và giữ đúng fallback. |
| Node toàn bộ File API + Tutor + Web | **46/46 PASS**, gồm Tutor 22 test (10 PoC + 12 boundary). |
| Deno locked type-check | **PASS**. |
| Actual Auth/Firestore + Storage HTTP fixture | **PASS, exit 0**, A/B, pending/wrong doc/version, provider/path, invalid range, exact byte SHA-256, v1/v2, QA/self-explain, citations thiếu/sai, quota/service failure, quyền đổi giữa read/extract/model, xóa nguồn và deny history/promotion. File API/07 regression pass. |
| Actual Auth/Firestore + real local Supabase Storage + installed PDF tools | **PASS, exit 0**, cùng contract, trích text thật đúng trang từ bytes đọc private bucket. Adapter model vẫn deterministic (không gọi Gemini thật). File API signed upload, checksum finalize, private bucket, A download/B deny/physical deletion pass. |
| Actual Android TV4 consumer contract | `EdgeAdaptersAndSummaryTest` **10/10 PASS**, Gradle 47s, chạy tại checkout cô lập đã build của #53 (SHA `f508c4a`; kiểm tra SHA-256 2 file adapter/test giống hệt develop hiện tại, Android không đổi). Range dạng object, fallbackNote, PERMISSION_DENIED, AI_UNAVAILABLE, 429/503, fail-closed default. |
| Bảo mật và phạm vi | Staged diff/whitespace và secret-pattern scan PASS (0 match). Không output key; chỉ dọn Firebase Emulator và stack local test tạo riêng, không chỉnh container khác. |

PDF v1 (`android/app/src/main/assets/mock/sample_lecture.pdf`, 8 trang, SHA-256 `b16d8f4554ad30d3675c94f94acd50a854f52341930fefcdeb485fda890b55cf`) và v2 (`supabase/tests/fixtures/source-note-replacement.pdf`, 1 trang, SHA-256 `cfbf811ba0eeea0a11d35ed83a548e17f94711ba284555915e560c8547376de3`). Topic fixture: v1 trang 2, v2 trang 1; khi v2 hiện hành, hỏi lại v1 vẫn đọc đúng hash/trang cũ. B tự gán owner/path A vẫn 403 và không đọc bytes; model không nhận text ngoài trang chọn. Cả hai harness xác nhận xóa nguồn thì 403 cho lần hỏi mới và không trả draft khi quyền thay đổi trong xử lý.

## Còn thiếu, review và rollback

- Chưa chọn extractor production/kiểm license, không OCR, không kiểm chứng chất lượng model Gemini, policy dữ liệu nhạy cảm/quota/rate limiting/hosted JWT/Cloud chưa nghiệm thu. Thử text tool đã cài chỉ là minh chứng local, không phải lựa chọn thư viện cho Edge. Không tự bật provider hoặc deploy.
- Chưa có UI 08, lịch sử revision xuyên phiên/offline, claim review của người dùng và promote note tự động; Rules/schema/producer-consumer cần chốt trước. 07 ghi chú thủ công độc lập, không phụ thuộc AI. Không claim UI fallback đã được nối, chỉ trả envelope để consumer dùng khi tích hợp. Không thêm 09/10 hoặc endpoint TV4.
- Review độc lập TV1 (Tech Lead) và TV4 (consumer hiện hành) về local boundary, envelope, CI và các gate còn lại. Revert PR theo quy trình; không migration, không dữ liệu Cloud cần rollback.
