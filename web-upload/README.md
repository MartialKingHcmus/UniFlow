# UniFlow Web Upload — F2.04 (TV2 · Huỳnh Vĩnh An)

Trang web tĩnh gọn nhẹ để sinh viên tải tài liệu từ laptop (kéo thả / chọn tệp) vào đúng môn học trên UniFlow.

## Bản minh họa (`?mode=mock`)

> **Giới hạn quan trọng ở chế độ mock:** Dữ liệu ở chế độ `USE_MOCK = true` chỉ lưu cục bộ trong `localStorage` của trình duyệt này và **không đồng bộ sang ứng dụng Android**. Bản này kiểm chứng giao diện, bộ kiểm tra hợp lệ tệp (tên/MIME/dung lượng/magic bytes), máy trạng thái tải lên (`PENDING → READY / FAILED / CANCELLED`), hủy/thử lại cùng `documentId`, và cô lập dữ liệu theo `UID`. Queue chỉ tồn tại trong phiên hiện tại. Đăng xuất hủy tác vụ chưa hoàn tất và xóa queue khỏi giao diện.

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
│       ├── config.js           # USE_MOCK, DOCUMENT_LIMITS (< 20 MiB), ALLOWED_MIME_TYPES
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

Sau đó mở `http://localhost:5000/?mode=mock` trên trình duyệt, hoặc chọn **Mở bản minh họa** từ trang gốc. Chỉ hai tài khoản demo có sẵn đăng nhập được.

## Cách chạy unit test

Không cần cài `node_modules` (yêu cầu Node.js >= 20):

```powershell
node --test web-upload/tests/web-upload.test.mjs
```

## Kết nối V2

Luồng thật dùng Firebase Auth, Firestore metadata và File Edge API của PoC 1 với Supabase Storage private. Nghiệm thu khi tài khoản A upload qua intent/finalize, Android của A đọc được và tài khoản B nhận `403`.
