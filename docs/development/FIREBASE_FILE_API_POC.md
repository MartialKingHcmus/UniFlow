# PoC File API trên Firebase

PoC thử luồng tài liệu học tập (`LEARNING_DOC`) với Firebase Auth, Cloud Functions, Firestore và Cloud Storage. Endpoint demo dùng lại logic intent, finalize, tải theo phiên bản và xóa của File API. Dữ liệu PoC dùng provider `FIREBASE_STORAGE` và chạy trong project `demo-uniflow`.

## Chạy kiểm thử

Từ thư mục gốc, cài dependencies theo lockfile của Functions:

```powershell
npm ci --prefix functions
npm --prefix functions run build
node --test functions/poc/firebase-files/cloud-storage.test.mjs supabase/tests/poc1-files-api.test.mjs
firebase emulators:exec --only auth,firestore,storage,functions --project demo-uniflow --config firebase/firebase.files-poc.json 'node firebase/tests/file-api-firebase-poc.mjs && node firebase/tests/storage-smoke.mjs'
```

Cấu hình `firebase/firebase.files-poc.json` chỉ nạp function `firebaseFilesPoc` trong thư mục PoC. Function yêu cầu Functions Emulator, project demo và địa chỉ loopback cho Auth, Firestore và Storage.

Bài tích hợp tạo hai tài khoản demo, tải hai phiên bản, retry intent và finalize, kiểm tra ghi đè, đọc bản v1 sau khi v2 thành bản hiện hành rồi xóa vật lý cả hai object. Bài test cũng kiểm tra tài khoản B bị từ chối và owner không tự ghi trạng thái READY hay đọc object trực tiếp từ Storage.

## Phạm vi kiểm chứng

- Auth và Rules được chạy bằng Firebase Emulator. Bytes được ghi, đọc và xóa trong Storage Emulator. Metadata theo UID và phiên bản được ghi trong Firestore Emulator.
- Cầu nối cục bộ phát grant ngắn hạn. Nó mô phỏng ghi mới bằng khóa ghi trong cùng worker và kiểm tra object tồn tại vì Storage Emulator đã bỏ qua precondition `ifGenerationMatch` trong lệnh `save` của fixture.
- Adapter Cloud Storage tạo yêu cầu ký V4 kèm `x-goog-if-generation-match: 0`. Unit test kiểm tra cấu hình gửi cho SDK. Contract của PoC trả thêm `requiredUploadHeaders`, và response Supabase hiện tại vẫn dùng các trường cũ. [Cloud Storage request preconditions](https://docs.cloud.google.com/storage/docs/request-preconditions)
- IAM của tài khoản ký, URL V4 thật, giới hạn ở bucket và CORS cần kiểm chứng trên bucket Firebase staging. [Giới hạn của Storage Emulator](https://firebase.google.com/docs/emulator-suite/connect_storage)

## Sau PoC

Nối Android và Web với endpoint Firebase và các header từ grant, rồi chạy upload, retry, đổi tài khoản và mở PDF ghim phiên bản trên staging. Khi triển khai song song, bổ sung đọc cả hai provider và kiểm tra việc chuyển metadata, phiên bản cùng các link ghi chú cũ trước khi tắt Supabase.
