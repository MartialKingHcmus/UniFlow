# Security

[Security Policy v1.0](SECURITY_POLICY.md) ghi policy đích về UID, quyền theo role, callable, Storage, dữ liệu nhạy cảm, môi trường và kiểm thử deny/allow. [Audit Security & Firebase](../reports/REPOSITORY_CONSISTENCY_AUDIT.md#e-security-và-firebase) ghi quyền hiện có và các khác biệt cần xử lý trước khi triển khai.

Nguồn enforcement của workspace: [Firestore Rules](../../firebase/firestore.rules), [Storage Rules](../../firebase/storage.rules) và [Functions](../../functions/src/index.ts). Khi review nhánh khác hoặc Cloud, dùng đúng SHA hoặc revision đang kiểm tra.
