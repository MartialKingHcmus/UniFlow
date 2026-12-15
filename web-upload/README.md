# UniFlow Web Upload — F2.04 (TV2 · Huỳnh Vĩnh An)

Trang web tĩnh gọn nhẹ để sinh viên tải tài liệu từ laptop (kéo thả / chọn tệp) vào đúng môn học trên UniFlow.

## Trạng thái hiện tại: Chế độ Mock (`USE_MOCK = true`)

> **Giới hạn quan trọng ở chế độ mock:** Dữ liệu ở chế độ `USE_MOCK = true` chỉ lưu cục bộ trong `localStorage` của trình duyệt này và **không đồng bộ sang ứng dụng Android**. Bản này kiểm chứng giao diện, bộ kiểm tra hợp lệ tệp (tên/MIME/dung lượng/magic bytes), máy trạng thái tải lên (`PENDING → READY / FAILED / CANCELLED`), hủy/thử lại cùng `documentId`, và cô lập dữ liệu theo `UID`. Đồng bộ thật laptop → Android cùng `UID` sẽ hoạt động khi chuyển `USE_MOCK = false` và nối Firebase.

## Cấu trúc thư mục

Bám theo `firebase/firebase.json` (`"hosting": { "public": "../web-upload/public" }`):

```text
web-upload/
├── .env.example
├── README.md
├── public/
│   ├── index.html
│   ├── css/
│   │   └── style.css
│   └── js/
│       ├── config.js           # USE_MOCK, DOCUMENT_LIMITS (25 MB TBD), ALLOWED_MIME_TYPES
│       ├── firebase-config.js  # Placeholder (không import SDK CDN khi mock, không chứa secret)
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

Sau đó mở `http://localhost:5000` trên trình duyệt.

## Cách chạy unit test

Không cần cài `node_modules` (yêu cầu Node.js >= 20):

```powershell
node --test web-upload/tests/web-upload.test.mjs
```

## Chuyển sang Firebase thật (giai đoạn sau)

1. Điền giá trị public web config vào bản cục bộ của `public/js/firebase-config.js` (không commit secret, không bao giờ đặt Gemini/SePay key ở trình duyệt).
2. Cài/nối Firebase Web SDK trong `auth.js`, `documents.js`, `uploader.js` (`uploadBytesResumable`), dùng chung `courses` của TV4 và `firebase/storage.rules`.
3. Đổi `USE_MOCK = false` trong `public/js/config.js` để tự động ẩn banner `"Dữ liệu minh họa"` và panel mô phỏng lỗi.
