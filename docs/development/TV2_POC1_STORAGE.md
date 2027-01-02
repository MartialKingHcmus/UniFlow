# TV2 PoC 1 — Private Storage Edge API

PoC cho UniFlow V2 · TV2 ``06`` Workspace tài liệu. API dùng Firebase Auth, Firestore và bucket Supabase private ``uniflow-private``. [Schema V2](../schema/SCHEMA_V2.md) · [Đặc tả kỹ thuật V2](../UNIFLOW_ENGINEERING_V2.html)

## Luồng file

| Endpoint | Hành vi |
|---|---|
| ``POST /v1/files/upload-intent`` | Kiểm tên, MIME và dung lượng ``< 20 MiB``. Firestore transaction giữ ``documentId``, phiên bản, intent và kết quả idempotency cùng lúc. Edge sinh object path, trả URL upload chỉ cho phép tạo object. |
| ``POST /v1/files/finalize`` | Kiểm owner, intent và thời hạn. Đọc bytes qua tài khoản Storage phía server để đối chiếu dung lượng, SHA-256 và MIME. Firestore chỉ đưa phiên bản sang ``READY`` sau khi đối chiếu thành công. |
| ``POST /v1/files/download-url`` | Kiểm owner hoặc grant của snapshot hiện hành. Xác nhận quyền lần nữa sau khi xin URL từ Storage. URL download hết hạn sau 10 phút. |
| ``DELETE /v1/files/{fileId}`` | Kiểm owner, ``expectedVersion`` và tham chiếu trong cùng transaction. Sau khi khóa tài liệu ở ``DELETING``, xóa object rồi ghi tombstone ``DELETED``. Retry cùng key tiếp tục thao tác đang dở. |
| ``POST /v1/maintenance/cleanup-orphans`` | Chỉ nhận ``X-Cron-Secret``. Lease và transaction ngăn cleanup chồng lấn với finalize. Hỗ trợ ``dryRun``. |

Supabase cấp URL upload có hiệu lực hai giờ. Intent của UniFlow hết hạn sau 15 phút. Cleanup chờ thêm khoảng đệm năm phút sau hạn dùng dài nhất của URL upload đã cấp. Sau khi xóa tài liệu, marker vẫn tồn tại đủ lâu để dọn tệp mà URL cũ có thể tải lại. Cấp hoặc thu hồi grant tác động đến URL download phát hành sau đó. [Supabase signed upload URLs](https://supabase.com/docs/reference/javascript/storage-from-createsigneduploadurl) · [Supabase upload FAQ](https://supabase.com/docs/guides/storage/uploads/faq)

## Firestore và phân quyền

- Tài liệu và phiên bản nằm tại ``users/{uid}/documents/{docId}/versions/{versionId}``. Tài liệu có ``provider: "SUPABASE"`` do server quản lý. Owner đọc được và có thể sửa topic, tag hoặc vị trí đọc. Rules vẫn cho phép thao tác trên tài liệu legacy như trước.
- Upload-intent replay và finalize (kể cả kết quả idempotency đã lưu) kiểm tra lại provider của tài liệu và phiên bản trước khi cấp URL hoặc ghi trạng thái. Metadata tài liệu sai provider trả ``404 NOT_FOUND``; phiên bản sai provider trả ``409 CONFLICT`` cho upload/finalize và ``404 NOT_FOUND`` cho download. Finalize kiểm tra lại ở transaction commit sau khi đọc bytes; download kiểm tra trước và sau khi ký URL. Đây là guard fail-closed của Supabase, không phải luồng chuyển provider hoặc thu hồi URL đã cấp.
- Hosted JWT gate phân biệt token không hợp lệ (``401 UNAUTHENTICATED``, gồm kid không có trong JWKS sau lần refresh thành công) với lỗi tạm thời khi lấy JWKS của Google (lỗi mạng/timeout, HTTP thất bại, JSON không đọc được hoặc keys không phải mảng: ``503 UNAVAILABLE``, ``error.retryable: true``). Cả hai đều từ chối truy cập dữ liệu/Storage; không trả chi tiết lỗi upstream. Client không cần refresh token chỉ vì JWKS tạm lỗi, có thể thử lại khi dịch vụ phục hồi.
- Các collection ``fileDocumentOwners``, ``fileUploadIntents``, ``fileMaintenance``, ``users/{uid}/fileOperations`` và ``users/{uid}/fileReadyHashes`` phục vụ tra owner, cleanup và idempotency. Firebase client không ghi được các đường dẫn này. Ledger không chứa signed URL.
- Producer ghi tham chiếu qua server vào ``users/{uid}/documents/{docId}/fileReferences/{refId}``. Transaction tạo tham chiếu kiểm tra tài liệu và phiên bản vẫn cho phép tham chiếu. Với Study Pack, bản ghi có ``kind: "PACK"``, ``packId``, ``snapshotId``, ``versionId``. Khi cấp URL, Edge kiểm tra pack ``PUBLISHED``, snapshot bất biến chứa đúng file, và grant hiện tại trong ``studyPacks/{packId}/grants/{targetUid}``. Các producer chéo phân hệ sẽ dùng contract này khi nối vào PoC.

## Chạy kiểm thử local

Yêu cầu Node 22+, Deno 2.9.10, JDK 25 (JDK 21 chạy được với Firebase CLI 15.39) và Firebase CLI 15.39. Chạy từ thư mục gốc repo.

```powershell
node --test supabase/tests/poc1-files-api.test.mjs
deno check --config supabase/functions/files-api/deno.json supabase/functions/files-api/index.ts
firebase emulators:exec --only auth,firestore --project demo-uniflow --config firebase/firebase.json 'deno run -A --config supabase/functions/files-api/deno.json supabase/tests/firestore-files-api.integration.mjs'
```

Bộ integration dùng Auth và Firestore Emulator thật cùng Storage HTTP fixture. Kịch bản bao gồm A/B, Firestore Rules cũ và mới, cấp/thu hồi grant, retry sau lỗi Storage, tranh chấp phiên bản, kiểm tra hash từ bytes và cleanup sau khi URL upload hết hiệu lực. Workflow ``File API PoC CI`` chạy cùng các kiểm tra này.

Cùng suite CI cũng chạy contract `07` trong `supabase/tests/source-note-contract.mjs`: A tạo/đọc/sửa/xóa ghi chú qua Firestore Rules thật, B bị từ chối đọc/ghi/xóa hoặc neo tài liệu của A; từ chối nguồn chưa READY, sai môn hoặc phiên bản/trang không hợp lệ. Sửa ghi chú giữ neo bất biến và tăng version; đọc đúng PDF v1 khi v2 thành bản hiện hành, xóa file trả `410 GONE` mà không xóa ghi chú. CI dùng Storage HTTP fixture. Runner `supabase/tests/source-notes.integration.mjs` dùng chung bộ kiểm tra với Supabase Storage local thật và tùy chọn Android; đây không phải bằng chứng Cloud; kiểm tra giao diện cảnh báo nguồn được mô tả riêng bên dưới.

Bản contract dùng hai PDF hợp lệ khác nhau: v1 `sample_lecture.pdf` (8 trang, SHA-256 `b16d8f4554ad30d3675c94f94acd50a854f52341930fefcdeb485fda890b55cf`) và v2 `supabase/tests/fixtures/source-note-replacement.pdf` (1 trang, SHA-256 `cfbf811ba0eeea0a11d35ed83a548e17f94711ba284555915e560c8547376de3`). Test đối chiếu hash ở finalize, tải chính xác bytes v1 từ neo ghi chú và bytes khác của v2 hiện hành. Đây là kết quả với Storage HTTP fixture, không thay thế nghiệm thu Storage thật.

### Kiểm tra ghi chú ghim nguồn trên Android

Dùng build debug kết nối Auth/Firestore Emulator project `demo-uniflow`; không dùng tài khoản hoặc cấu hình Cloud. Từ thư mục gốc repo:

```powershell
node firebase/tests/write-demo-google-services.mjs
Push-Location android
.\gradlew.bat --offline --no-daemon --console=plain --max-workers=2 -PlearningFilesApiUrl=http://10.0.2.2:8787 testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
Pop-Location
adb devices
# Chọn đúng serial của AVD local riêng đang chạy.
$device = "emulator-5564"
adb -s $device install -r android/app/build/outputs/apk/debug/app-debug.apk
adb -s $device install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
firebase emulators:exec --only auth,firestore --project demo-uniflow --config firebase/firebase.json "adb -s $device shell am instrument -w -e class vn.hcmus.uniflow.feature.learning.LearningNoteSourceStatusInstrumentedTest vn.hcmus.uniflow.test/androidx.test.runner.AndroidJUnitRunner"
```

Nếu chưa có dependency Android trong cache, chuẩn bị theo hướng dẫn môi trường repo trước khi dùng `--offline`. Test dùng `SourceNotesScreen` thật trong Compose test Activity; tạo owner demo và metadata tài liệu/phiên bản qua server fixture cục bộ, sử dụng SDK/Rules thật cho ghi chú. Kiểm tra tạo/sửa/xóa owner, chủ đề/trạng thái, queue, saved-state cùng owner, pending edit khi ngắt mạng Firestore, version conflict và bản nháp, cảnh báo nguồn v2/đang xóa/đã xóa, callback neo v1/trang 2 và đổi phiên A/B. Có thể thêm `-e captureEvidence true` vào lệnh instrumentation để lưu PNG bằng `captureToImage` trong thư mục files của app debug.

Minh chứng ghi trong [mục TV2](../reports/pr-evidence/index.html#tv2): commit `ee80b79bc717041b3fea263d3773ce82afc089e2`, Pixel 7 Android 14/API 34 (bổ sung cấp màn hình), instrumentation PASS 1 test, 185.887s; 272 unit test, lint và build thành công. Chưa chứng minh điều hướng MainActivity đầy đủ (API 37 crash trước assertion; API 34 timeout chờ menu Học tập ở harness cũ), API 35/36 chính, tải PDF thật từ Storage trên Android, hay hosted PoC. Saved-state và pending trong bài test không phải bảo đảm khôi phục offline qua mọi lần dừng tiến trình. Cloud vẫn HOLD.

### Chạy thêm với Supabase Storage local

Dùng một stack Supabase local đã áp dụng migration `202612250001_uniflow_private_bucket.sql`. Lấy URL API và service-role key của stack local từ `supabase status`. Truyền hai giá trị cho tiến trình kiểm thử qua `UNIFLOW_LOCAL_STORAGE_URL` và `UNIFLOW_LOCAL_STORAGE_SERVICE_ROLE_KEY`, rồi chạy lại lệnh integration ở trên. Script chỉ chấp nhận API trên loopback. Nếu gọi trực tiếp Storage thay vì qua gateway, đặt `UNIFLOW_LOCAL_STORAGE_DIRECT=1`.

Chế độ này dùng cùng Firebase Emulator và kiểm tra với Storage thật. A tải lên bằng signed URL, finalize và đọc lại đúng bytes. B bị từ chối. URL công khai không đọc được object trong bucket private. Smoke tự xóa file thử và kiểm tra URL đã cấp cũng không đọc lại được bytes sau khi xóa.

## Smoke test môi trường PoC

Trên môi trường do Tech Lead cấp, cần áp dụng migration private bucket, Firestore Rules và triển khai ``files-api``. Entrypoint yêu cầu ``FIREBASE_PROJECT_ID``, ``FIREBASE_SERVICE_ACCOUNT_BASE64``, ``SUPABASE_URL``, ``SUPABASE_SERVICE_ROLE_KEY`` và ``UNIFLOW_CRON_SECRET``. Có thể cấu hình ``UNIFLOW_WEB_ORIGINS`` bằng danh sách origin Firebase Hosting được phép, phân cách bằng dấu phẩy. Chỉ đưa thông tin xác thực server qua secret store. Gateway dùng cấu hình riêng cho ``files-api`` vì Edge tự xác minh Firebase ID token và xác thực Cron. [Supabase Function Configuration](https://supabase.com/docs/guides/functions/function-configuration)

Cấp hai Firebase ID token ngắn hạn cho tài khoản test A và B qua secret store của runner. Chạy smoke test trên project test đã cấp riêng.

```powershell
# Runner đã được cấp UNIFLOW_POC_EDGE_URL, UNIFLOW_POC_FIREBASE_TOKEN_A và UNIFLOW_POC_FIREBASE_TOKEN_B.
node supabase/tests/hosted-files-api-smoke.mjs
```

``UNIFLOW_POC_EDGE_URL`` có dạng ``https://<poc-project>.supabase.co/functions/v1/files-api``. Smoke tạo một file thử, xác nhận A upload/finalize/download được, B bị từ chối, rồi dọn file thử. Kiểm tra tiếp việc thu hồi grant và chạy Cron cleanup trong môi trường PoC. Luồng từ Web Upload sang Android thuộc tích hợp client của ``06`` và cần nghiệm thu riêng trên hai client.
