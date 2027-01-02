# UniFlow Web Upload — F2.04 (TV2 · Huỳnh Vĩnh An)

Trang web tĩnh gọn nhẹ để sinh viên tải tài liệu từ laptop (kéo thả / chọn tệp) vào đúng môn học trên UniFlow.

## Bản minh họa (`?mode=mock`)

> **Giới hạn quan trọng ở chế độ mock:** Dữ liệu ở chế độ `USE_MOCK = true` chỉ lưu cục bộ trong `localStorage` của trình duyệt này và **không đồng bộ sang ứng dụng Android**. Bản này kiểm chứng giao diện, bộ kiểm tra hợp lệ tệp (tên/MIME/dung lượng/magic bytes), máy trạng thái tải lên (`PENDING → READY / FAILED / CANCELLED`), hủy/thử lại cùng `documentId`, và cô lập dữ liệu theo `UID`. Queue chỉ tồn tại trong phiên hiện tại. Đăng xuất hủy tác vụ chưa hoàn tất và xóa queue khỏi giao diện.

## Cấu trúc thư mục

Bám theo `firebase/firebase.json` (`"hosting": { "public": "../web-upload/public" }`):

```text
web-upload/
├── .env.example       # Web client fields only
├── README.md
├── public/
│   ├── index.html
│   ├── css/
│   │   └── style.css
│   └── js/
│       ├── config.js           # USE_MOCK, DOCUMENT_LIMITS (< 20 MiB), ALLOWED_MIME_TYPES
│       ├── firebase-config.js  # Cấu hình Firebase Web và endpoint File API
│       ├── firebase-client.js  # Đăng nhập và đọc Firestore theo tài khoản
│       ├── file-api.js         # Intent, upload signed URL, finalize và xóa
│       ├── validator.js        # Validate tên, dung lượng, MIME, magic bytes (PDF/PNG/JPEG)
│       ├── auth.js             # Lớp trừu tượng Auth (mock_uid_an / mock_uid_other)
│       ├── documents.js        # Lớp trừu tượng danh sách môn & metadata tài liệu READY
│       ├── uploader.js         # Máy trạng thái upload: progress / cancel / retry cùng documentId
│       └── app.js              # Gắn sự kiện DOM
└── tests/
    └── web-upload.test.mjs     # Unit test chạy bằng Node built-in test runner
```

## Cách chạy cục bộ

Chọn một trong các cách sau (từ thư mục gốc repo):

```powershell
# Cách 1: Python có sẵn
python -m http.server 5000 -d web-upload/public

# Cách 2: npx serve
npx serve web-upload/public -l 5000

# Cách 3: Firebase Hosting Emulator (nếu đã cài firebase-tools)
cd firebase; firebase emulators:start --only hosting
```

Sau đó mở `http://localhost:5000/?mode=mock` trên trình duyệt, hoặc chọn **Mở bản minh họa** từ trang gốc. Chỉ hai tài khoản demo có sẵn đăng nhập được.

## Cách chạy unit test

Không cần cài `node_modules` (yêu cầu Node.js >= 20):

```powershell
node --test web-upload/tests/web-upload.test.mjs
```

## Kết nối V2

Web dùng Firebase Auth để đăng nhập và Firestore để đọc môn học cùng metadata. File API cấp URL tải lên Supabase Storage và xác minh tệp trước khi chuyển tài liệu sang READY.

### Chạy với emulator

1. Khởi động Supabase Storage cục bộ và áp dụng migration bucket `supabase/migrations/202612250001_uniflow_private_bucket.sql`. Cấu hình `UNIFLOW_LOCAL_STORAGE_URL` cùng `UNIFLOW_LOCAL_STORAGE_SERVICE_ROLE_KEY` trong môi trường server. Đặt `UNIFLOW_LOCAL_STORAGE_DIRECT=1` nếu URL trỏ thẳng đến Storage API.
2. Chạy bridge từ thư mục gốc với Firebase Auth và Firestore Emulator.

   ```powershell
   firebase emulators:exec --only auth,firestore --project demo-uniflow --config firebase/firebase.json 'deno run -A --frozen --config supabase/functions/files-api/deno.json supabase/tests/local-learning-files-api.mjs'
   ```

3. Mở [Web Upload Emulator](http://127.0.0.1:8787/?mode=firebase-emulator). Đăng nhập bằng tài khoản trong Auth Emulator đã có môn học, hoặc tạo môn từ ứng dụng UniFlow nối cùng Firestore Emulator. Android AVD dùng tùy chọn Gradle `-PlearningFilesApiUrl=http://10.0.2.2:8787`.

Đổi script trong lệnh trên thành `supabase/tests/learning-clients.integration.mjs` để chạy bài kiểm thử tích hợp. Bài kiểm thử tự tạo tài khoản và dữ liệu demo. Đặt `UNIFLOW_RUN_BROWSER_INTEGRATION=1` để chạy thêm bài kiểm thử Chromium khi Python đã có Playwright và Chromium.

Để kiểm tra **cùng documentId PDF từ Chromium sang Android MainActivity, v1/trang ghim sau v2, xóa nguồn và A/B**, bật thêm `UNIFLOW_RUN_ANDROID_INTEGRATION=1` và `UNIFLOW_RUN_CROSS_CLIENT_PDF=1`, chọn AVD riêng. Xem [lệnh tái lập, kết quả real local Storage và giới hạn](../docs/development/TV2_POC1_STORAGE.md#kiểm-thử-tích-hợp-web--android--ghi-chú-ghim-pdf-thật).

### Cấu hình triển khai

Dùng [mẫu Web riêng](.env.example) để tạo `uniflow-client.env` ngoài repo. Không dùng mẫu `.env.example` ở gốc repo (dành riêng cho Gemini/AI local), và không đưa khóa Gemini hay backend vào cấu hình Web. Điền Firebase Web client config và File API URL theo [hướng dẫn staging](../docs/development/TEAM_SETUP.md#web-client-staging). Giữ nguyên placeholder `public/js/firebase-config.js` trong Git.

Chạy từ thư mục gốc với đường dẫn tuyệt đối và thư mục đầu ra chưa tồn tại.

```powershell
node scripts/package-web-upload.mjs "C:\Users\Khoa\.uniflow-secrets\uniflow-client.env" "D:\UniFlow\build\uniflow-hosting-artifact"
node scripts/hosting-artifact-hashes.mjs "D:\UniFlow\build\uniflow-hosting-artifact"
```

Artifact chứa cấu hình client công khai. Service role, service account và Cron secret chỉ dùng ở server. Lưu hash của `SHA256.json` trong deployment manifest và dùng artifact đã duyệt cho Firebase Hosting.
