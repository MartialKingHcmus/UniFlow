# Firebase

Thư mục này chứa cấu hình và Firestore rules/indexes của UniFlow.

## Deploy Firestore

Cài Firebase CLI, đăng nhập và chọn project phù hợp ở môi trường local, sau đó chạy:

```sh
firebase deploy --only firestore --project YOUR_PROJECT_ID
```

Thay `YOUR_PROJECT_ID` bằng project ID thật của môi trường deploy.

Không commit `.firebaserc` chứa project thật nếu nhóm muốn giữ cấu hình project riêng. Không commit file service account; dùng cơ chế quản lý secrets phù hợp cho môi trường triển khai.

Firestore rules hiện mặc định từ chối toàn bộ truy cập. Chỉ mở quyền theo từng collection sau khi schema được thống nhất.
