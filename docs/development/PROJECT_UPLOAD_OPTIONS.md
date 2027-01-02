# Upload dự án — đề xuất cho Nam/TV3

Đối chiếu tài liệu chính thức ngày **18/12/2026**. Đây là lựa chọn kiến trúc để
team duyệt; chưa tạo bucket, bật billing, thêm credentials hay mở project upload.

| Lựa chọn | Quota/điều kiện hiện tại | Ý nghĩa với UniFlow |
|---|---|---|
| Firebase Storage | Cần Blaze/billing; vẫn có quota không tính phí tùy bucket/region | Ít thay đổi nhất: đang có Firebase Auth, Firestore, Storage SDK và Rules. Cần hoàn thiện contract TV2/A05 cho project scope. |
| Supabase Free | 1 GB file storage, 5 GB egress; project Free có chính sách pause sau một tuần không hoạt động | Hợp PoC dung lượng nhỏ. Hỗ trợ Firebase Auth, nhưng membership trong Firestore chưa tự trở thành Storage policy. |
| Cloudflare R2 Standard | 10 GB-month/tháng, 1 triệu Class A và 10 triệu Class B operations; egress miễn phí | Hợp kho object lớn hơn. Có subscription/checkout và tính phí phần vượt quota; cần adapter và cổng xác thực riêng. |

Nguồn: [Firebase Storage billing](https://firebase.google.com/docs/storage/faqs-storage-changes-announced-sept-2024),
[Supabase pricing](https://supabase.com/pricing),
[R2 pricing](https://developers.cloudflare.com/r2/pricing/),
[R2 setup](https://developers.cloudflare.com/r2/get-started/).
Quota miễn phí không có nghĩa mọi cách dùng đều miễn phí hoặc không cần billing.

**Đề xuất:** nếu team chấp nhận Blaze và đã có project chung, hoàn thiện Firebase
Storage trước để giữ cùng tech stack. Nếu yêu cầu ưu tiên gói Free dung lượng
nhỏ, thử Supabase qua adapter riêng. R2 là lựa chọn khi quota object/egress là
ưu tiên. Không đổi nhà cung cấp chỉ ở UI: quyền truy cập và lifecycle cũng phải
được tích hợp/test.

Đổi kho file cũng không tự làm backend hiện tại hết cần billing: triển khai
[Cloud Functions Firebase yêu cầu Blaze](https://firebase.google.com/docs/functions/get-started).
Nếu tránh Blaze cho cả ứng dụng, cần thiết kế/deploy backend khác cho Project
commands và AI, vượt phạm vi đổi storage đơn thuần.

## Luồng upload nên triển khai

1. Android chọn file qua system picker. Kiểm tra tên, loại, khả năng đọc và dung
   lượng. Giữ giới hạn hiện tại **dưới 20 MiB** cho đến khi TV2/Khoa chốt khác;
   không dùng giới hạn 25 MiB của mock làm chuẩn server.
2. Backend xác thực Firebase ID token, project chưa xóa và membership hiện hành.
   Ban đầu chỉ Owner/Leader tạo/xóa file theo contract chung.
3. Tạo metadata `PENDING` tại `projects/{pid}/documents/{documentId}` và object
   private tại path theo cùng project/documentId. Không lưu binary trong Firestore.
4. Upload bằng Firebase SDK + Rules, hoặc URL upload có hạn sau khi backend đã
   kiểm tra quyền. Hiển thị tiến độ/hủy/thử lại; retry giữ documentId để tránh trùng.
5. Backend kiểm tra object thực tế (size/type/path/checksum khi áp dụng), recheck
   quyền rồi chuyển `READY`. Không tin metadata hoặc nút “upload thành công” từ client.
6. Tải bằng SDK có Rules hoặc cổng đọc xác thực. Với signed URL, kiểm tra membership
   trước mỗi lần cấp và dùng TTL ngắn. URL đã cấp còn truy cập được tới khi hết hạn;
   nếu cần thu hồi ngay, dùng proxy xác thực mỗi lượt tải.
7. Xóa dùng trạng thái `DELETING`, retry idempotent và xử lý object/metadata bị lệch;
   không bật cleanup tự động trước khi có retention policy.

Đây là đề xuất bám [schema file chung](../schema/documents.md), không phải
khẳng định upload đã được bật. Vẫn cần kiểm tra allow/deny, user ngoài dự án,
member bị thu hồi, project đã xóa, file lỗi/gián đoạn và retry.

## Nếu chọn Supabase hoặc R2

- Giữ Firebase Auth/Firestore làm nguồn UID và membership chuẩn. [Supabase hỗ
  trợ Firebase Auth](https://supabase.com/docs/guides/auth/third-party/firebase-auth),
  nhưng phải cấu hình đúng issuer/claims và quyền Storage; không suy luận “đăng
  nhập được” đồng nghĩa “đọc mọi project được”. Không đổi global claims/Rules ngoài review.
- Dùng bucket private; metadata lưu provider/object key, không lưu public URL cố định.
  [Supabase Storage access control](https://supabase.com/docs/guides/storage/security/access-control).
- Service-role/S3 secrets chỉ ở backend. APK không chứa quyền quản trị storage.
- Adapter phải cùng semantics upload/get/download/delete/retry và phân biệt
  permission-denied, not-found, network, upload failure. Không import implementation
  từ package Learning vào Project.
- TV2 sở hữu file lifecycle; TV3 sở hữu quyền Project; Khoa review shared infrastructure
  và kiểm soát deployment. Chốt một contract trước khi mở upload thật.
