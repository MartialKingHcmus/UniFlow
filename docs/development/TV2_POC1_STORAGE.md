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

### Kiểm thử tích hợp Web → Android → ghi chú ghim PDF thật

Ca tích hợp tùy chọn `06/07` dùng **cùng owner, môn và documentId** từ Chromium đến MainActivity, không tạo metadata tài liệu giả. Trước khi chạy, chuẩn bị stack Supabase local riêng có migration private bucket (phần trên), Auth/Firestore Emulator chưa chạy, Python Playwright và Chromium, cùng AVD/device được phép sử dụng. Tạo debug fixture và build APK với `-PlearningFilesApiUrl=http://10.0.2.2:8787` như phần Android trên.

```powershell
# Chỉ lấy URL loopback và service-role dùng một lần từ stack test local riêng.
# UNIFLOW_LOCAL_STORAGE_URL và UNIFLOW_LOCAL_STORAGE_SERVICE_ROLE_KEY phải đã có
# trong môi trường tiến trình server; không dùng/ghi key Cloud.
$env:UNIFLOW_RUN_BROWSER_INTEGRATION = "1"
$env:UNIFLOW_RUN_ANDROID_INTEGRATION = "1"
$env:UNIFLOW_RUN_CROSS_CLIENT_PDF = "1"
$env:UNIFLOW_ADB = "adb" # hoặc đường dẫn adb trên máy
$env:UNIFLOW_ANDROID_DEVICE = "emulator-5564" # chọn đúng serial test riêng
# Tùy chọn: thư mục đã tạo, ngoài Git, để lưu 7 PNG thực tế.
# $env:UNIFLOW_PR_CROSS_CLIENT_EVIDENCE_DIR = "<local-output-directory>"
firebase emulators:exec --only auth,firestore --project demo-uniflow --config firebase/firebase.json 'deno run -A --frozen --config supabase/functions/files-api/deno.json supabase/tests/learning-clients.integration.mjs'
# Bỏ cờ Android khi chạy contract Storage độc lập:
Remove-Item Env:UNIFLOW_RUN_ANDROID_INTEGRATION
firebase emulators:exec --only auth,firestore --project demo-uniflow --config firebase/firebase.json 'deno run -A --frozen --config supabase/functions/files-api/deno.json supabase/tests/source-notes.integration.mjs'
```

Cross-client mode yêu cầu cả Browser và Android; runner đợi tối đa 180 giây cho đúng AVD boot để có thể chạy Chromium trước, tắt Chromium rồi mới chạy AVD trên máy ít RAM. Runner tự tạo hai tài khoản Auth Emulator dùng một lần và môn Algorithms. Không dùng tài khoản thật, không chạy reader test trên Cloud. PDF v1/v2 dùng chính hai fixture/hash nêu ở trên.

| Ca kiểm tra local | Kết quả thực tế trên candidate |
|---|---|
| Chromium owner A tải PDF 8 trang; test làm mất phản hồi finalize sau commit thật, UI retry cùng key và chỉ một PUT | PASS, một PDF READY v1, metadata SHA đúng; B không thấy tài liệu/hàng đợi |
| Android upload/đọc PDF hồi quy | `LearningFilesInstrumentedTest` PASS 1/1, 34.695s |
| Android MainActivity Learning → Algorithms → Reader v1 trang 2/8 → ghi chú | `createsPinnedNoteFromBrowserPdf` PASS 1/1, 118.015s; đúng bytes/hash và neo docId/v1/trang 2 của PDF từ Web |
| Tạo v2 khác 1 trang qua File API; xóa cache v1 của riêng fixture và mở nguồn ghi chú; mở từ cache ấm khi ngắt mạng Firestore SDK; mở bản hiện hành v2 | `reopensPinnedBytesAfterReplacementAndVerifiesDeletionAndIsolation` PASS 1/1, 134.982s (cả pha 2); tải lạnh lại đúng v1 trang 2/8, v2 trang 1/1 có hash khác; UNKNOWN khi SDK chưa xác minh nguồn |
| DELETE nguồn qua File API, kiểm tra tombstone/410, ghi chú còn, link disabled; A/B sai quyền | PASS trong pha 2; B không thấy dữ liệu A trong app, B API 403 trước xóa; A xin URL mới sau xóa trả 410 |
| `source-notes.integration.mjs` với Storage thật | PASS exit 0, A/B Rules CRUD, optimistic version, immutable anchor, v1/v2 khác bytes/hash, xóa nguồn giữ note |

Môi trường đã chạy: candidate `e7f3e200213099eb2b13fba1644ccaf41b45b3d5`, Windows, JDK 21.0.7, Node 24.16.0, Deno 2.9.10, Firebase CLI 15.39, Supabase CLI 2.122.1 và Storage API v1.84.19 trên Docker Desktop 29.4.0 (stack mới riêng, migration thật), Chromium Playwright 1.58.0, Pixel 7 AVD read-only Android 14/API 34. Cả hai runner `emulators:exec` thoát 0. Android 272/272 JVM tests, lint/build và các APK debug đạt (full build 6m51s; kiểm tra lại candidate e7f3e20 dùng cache Gradle thành công 51s, 85 task up-to-date); Node 30/30, Deno check với lockfile đã ghim. [Ảnh thực tế mục TV2](../reports/pr-evidence/index.html#tv2). Test MainActivity dùng tag `nav-learning` sẵn có (tab chưa chọn chỉ render icon, nên selector text cũ không tìm được). Đây là minh chứng tích hợp local bổ sung cho ca cảnh báo riêng ở trên.

**Chưa nghiệm thu:** API 35/36 baseline chưa cài trên máy chạy; API 34 là bổ sung. V2 và DELETE đi qua File API như contract, chưa xác nhận UI thay bản/dedup/xóa cache/trạng thái offline đầy đủ. Firestore SDK offline + cache ấm không đồng nghĩa airplane mode. Chưa chờ hết TTL signed URL thật, chưa chạy hosted/JWT cloud hoặc E2E Cloud/F7; Foundation vẫn CLOUD_PENDING/HOLD. Không tuyên bố DONE toàn bộ 06/07. Runner dùng dữ liệu test disposable; chỉ dọn stack/AVD tạo riêng khi kết thúc, giữ các container và workspace khác nguyên trạng.

## Smoke test môi trường PoC

Trên môi trường do Tech Lead cấp, cần áp dụng migration private bucket, Firestore Rules và triển khai ``files-api``. Entrypoint yêu cầu ``FIREBASE_PROJECT_ID``, ``FIREBASE_SERVICE_ACCOUNT_BASE64``, ``SUPABASE_URL``, ``SUPABASE_SERVICE_ROLE_KEY`` và ``UNIFLOW_CRON_SECRET``. Có thể cấu hình ``UNIFLOW_WEB_ORIGINS`` bằng danh sách origin Firebase Hosting được phép, phân cách bằng dấu phẩy. Chỉ đưa thông tin xác thực server qua secret store. Gateway dùng cấu hình riêng cho ``files-api`` vì Edge tự xác minh Firebase ID token và xác thực Cron. [Supabase Function Configuration](https://supabase.com/docs/guides/functions/function-configuration)

Cấp hai Firebase ID token ngắn hạn cho tài khoản test A và B qua secret store của runner. Chạy smoke test trên project test đã cấp riêng.

```powershell
# Runner đã được cấp UNIFLOW_POC_EDGE_URL, UNIFLOW_POC_FIREBASE_TOKEN_A và UNIFLOW_POC_FIREBASE_TOKEN_B.
node supabase/tests/hosted-files-api-smoke.mjs
```

``UNIFLOW_POC_EDGE_URL`` có dạng ``https://<poc-project>.supabase.co/functions/v1/files-api``. Smoke tạo một file thử, xác nhận A upload/finalize/download được, B bị từ chối, rồi dọn file thử. Kiểm tra tiếp việc thu hồi grant và chạy Cron cleanup trong môi trường PoC. Luồng từ Web Upload sang Android thuộc tích hợp client của ``06`` và cần nghiệm thu riêng trên hai client.
