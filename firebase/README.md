# Firebase

Thư mục này chứa cấu hình Emulator, Firestore/Storage Rules và indexes của UniFlow. Xem [hướng dẫn Firebase Foundation](../docs/development/FIREBASE_FOUNDATION.md) để chạy local và seed tài khoản thử nghiệm.

`.firebaserc` ở gốc repo chỉ trỏ tới project giả `demo-uniflow`. Android debug cũng chỉ nối Emulator. Không chạy `firebase init` vì repo đã có cấu hình. Không commit `android/app/google-services.json`, service account hoặc khóa riêng.

Firestore Rules hiện mở quyền theo UID cho các collection cá nhân đã có contract, giới hạn sự kiện theo trường bắt buộc và mặc định từ chối đường dẫn chưa đặc tả. Quyền ghi notification, project và opportunity còn bị giới hạn. Storage Rules đã qua 8 kiểm tra owner/deny cơ bản trên Emulator; quyền project member và giới hạn kích thước vẫn cần test riêng. Không deploy rules hoặc Functions lên cloud khi chưa được nhóm duyệt.

Khi đã có quyết định triển khai, luôn ghi rõ `--config firebase/firebase.json --project PROJECT_ID_DA_DUOC_DUYET` trong lệnh deploy và review diff rules trước đó. Không dùng project mặc định demo cho cloud deployment.
