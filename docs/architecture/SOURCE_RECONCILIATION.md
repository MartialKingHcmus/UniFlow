# Source Reconciliation — Workspace Snapshot 13/12/2026

> Bản ghi lịch sử của workspace TV1 ngày 13/12. PR governance dựa trên develop `969a91a` và giữ nguyên Rules của SHA đó. Các mục “root snapshot” dưới đây mô tả TV1 `d77bbf0`. [Audit theo SHA](../reports/REPOSITORY_CONSISTENCY_AUDIT.md)

## 1. Quy tắc nguồn sự thật

1. Baseline v3.1 là nguồn phạm vi sản phẩm.
2. Repository root là snapshot code/Rules chính để đánh giá hiện trạng trong ZIP.
3. A02/A03 worktree cung cấp tài liệu governance/môi trường mới hơn; nội dung cần hợp nhất có kiểm soát.
4. Không coi file trong `build/*` là đã merge vào `develop`.
5. Tài liệu hoặc interface không phải bằng chứng implementation hoàn thành.

## 2. Khác biệt đã phát hiện

| Hạng mục | Khác biệt | Cách xử lý v1.0 |
|---|---|---|
| ADR-001 | Root ghi Pending; A02 ghi Accepted cho Compose/Material 3/MVVM/single app module | Dùng quyết định A02; giữ caveat yêu cầu học phần |
| DECISIONS | Root chưa ghi Tech Lead; A02 đã xác nhận Khoa | Chuẩn hóa TV1 là Tech Lead |
| TEAM_OWNERSHIP | Root ghi Auth/backend owner pending | Ban hành assignment v1.0 và ghi rõ là quyết định mới |
| CONTRACT_MATRIX | Root ngắn hơn A02 | Hợp nhất; không coi A06 proposals là schema deployed |
| FIREBASE_FOUNDATION | A03 có hướng dẫn môi trường chi tiết hơn | Dùng nội dung A03 có kiểm soát |
| Firestore Rules | Root có validation riêng cho CLASS; A02 worktree Rules đơn giản hơn | Giữ root Rules; không copy đè bản A02 |
| Deadline | Root cho phép `DEADLINE` trong Events; A02 đề xuất collection riêng | Tách Deadline trong schema đích, cần migration/Rules PR |
| Documents | Root dùng user path; project Storage path chưa hoàn chỉnh | Giữ personal path; project metadata chuyển sang project subcollection trong target |
| Shared Contracts | CourseRef/SemesterRef tối giản; FileRepository chỉ có get; thiếu NotificationRepository | Tài liệu định nghĩa contract đích; implementation qua PR |
| Local dev script | A03 script nằm trong worktree `build/shared-development-environment/scripts/` | Không giả định đã có ở root |
| Functions runtime | Package khai báo Node 22; A03 test Node 22.24.0 nhưng dependency có cảnh báo Node >=24.12.0; A01 test Node 24 | Chưa tự nâng runtime; phải kiểm tra trước deploy |

## 3. Firestore Rules hiện trạng trong root snapshot

- `/users/{uid}` trực tiếp bị deny; profile chưa được mở.
- `semesters`, `courses`, `courseAttempts`: owner read/write.
- `events`: owner read/delete; create/update qua `validEvent`, có interval và CLASS validation.
- `documents`, `applications`: owner read/write; field validation còn cần tăng cường.
- `notifications`: owner read, client write bị chặn.
- `projects` và subcollections: member read, write bị chặn.
- `opportunities`: read khi `status == APPROVED`; client write bị chặn.
- Catch-all deny.

Storage:
- Personal document path: owner read/delete; create/update owner-only, size dưới 20 MiB.
- Project path: member read, write bị chặn.
- Catch-all deny.
- MIME validation/project role-specific write chưa được chứng minh.

## 4. Test-count discrepancy

Báo cáo A01/A03 ghi Firestore Rules 10/10 và Storage Rules 8/8 ở candidate tương ứng. Script Firestore trong root snapshot hiện có nhiều assertion hơn và in 13 checks. Đây là các snapshot khác nhau; phải chạy lại script trên commit mới và ghi đúng output.

## 5. Cloud status

`uniflow-dev-9100d` xuất hiện trong local configuration/metadata nhưng A01/A03 chưa xác minh đầy đủ Firebase Console, Auth providers, Firestore region, Storage bucket, billing, deployed Rules/Functions và multi-device behavior. Không gọi Cloud dev là Ready trước khi có evidence.

## 6. Khi hợp nhất tài liệu

- Diff root với A02/A03 trước khi copy.
- Giữ validation hiện có trong Rules root.
- Chỉ thay schema khi có migration plan.
- Không đưa script/worktree vào root nếu chưa kiểm tra dependencies và đường dẫn.
- Không sửa code/Rules trong PR tài liệu governance.
