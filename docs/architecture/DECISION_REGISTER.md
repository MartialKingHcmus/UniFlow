# UniFlow Decision Register

Ngày cập nhật: 14/12/2026 · Owner: Tech Lead — TV1

> **Đối chiếu 14/12/2026.** A02 được merge tại `6ac66fb`. Bộ v1.0 đặt trên develop `969a91a`. Các mục D-101–D-110 giữ điều kiện hiệu lực ở [ADR-002](ADR-002-shared-foundation-governance.md). Xem [vấn đề còn mở và bằng chứng](../reports/REPOSITORY_CONSISTENCY_AUDIT.md#i-pending-decisions).

## 1. Trạng thái

- `CONFIRMED`: đã xác nhận trong A02.
- `DECIDED_V1`: quyết định mới do Tech Lead ban hành trong v1.0.
- `PENDING`: thiếu xác minh hoặc implementation owner.
- `BLOCKED`: thiếu quyền/môi trường/evidence.
- `IMPLEMENTED`: chỉ dùng khi code đã merge.
- `VERIFIED`: chỉ dùng khi có test evidence đúng commit/môi trường.

## 2. Đã xác nhận trong A02

| ID | Quyết định | Trạng thái |
|---|---|---|
| D-001 | Baseline v3.1, 74 Feature ID, 25 màn hình | `CONFIRMED` |
| D-002 | Võ Minh Khoa (TV1) là Tech Lead và Firebase Foundation owner | `CONFIRMED` |
| D-003 | Kotlin, Compose, Material 3, MVVM, single app module | `CONFIRMED` |
| D-004 | Firebase SDK cho CRUD được Rules cho phép; callable cho privileged actions; scheduled jobs; HTTPS webhook P2 | `CONFIRMED` |
| D-005 | `main` ổn định, `develop` tích hợp, feature branch qua PR | `CONFIRMED` |

## 3. Quyết định mới trong v1.0

| ID | Quyết định | Owner | Trạng thái |
|---|---|---|---|
| D-101 | TV1 chịu trách nhiệm Auth/Session/Profile implementation và technical governance | TV1 | `DECIDED_V1` |
| D-102 | TV4 là canonical producer cho Course/Semester/Course Attempts/Academic Summary | TV4 | `DECIDED_V1` |
| D-103 | Deadline mới tách khỏi Events, lưu trong `users/{uid}/deadlines` | TV1 | `DECIDED_V1` |
| D-104 | Project document metadata nằm trong `projects/{projectId}/documents` | TV2 + TV3 | `DECIDED_V1` |
| D-105 | Project create/membership/role mutation là privileged; không mở client write rộng | TV3 + TV1 | `DECIDED_V1` |
| D-106 | Availability chỉ trả Free/Busy, cần opt-in và revocation | TV1 | `DECIDED_V1` |
| D-107 | Linked Event là projection, không duplicate source records | TV5/TV3 sở hữu nguồn tương ứng, TV1 sở hữu Calendar aggregation | `DECIDED_V1` |
| D-108 | Notification do server tạo; client chỉ update `readAt` sau khi Rules được test | TV1 | `DECIDED_V1` |
| D-109 | A05 được định nghĩa là Security & Rules Readiness | TV1 | `DECIDED_V1` |
| D-110 | Repository root là canonical; worktree copies không tự thay thế root | TV1 | `DECIDED_V1` |
| D-111 | Chuẩn Android & Toolchain Baseline: `minSdk 24`, `targetSdk 36` (Android 16), `compileSdk 37`, Java 11 bytecode, JDK 25 build / JDK 21 Emulator, Node 22 Functions, AVD test chuẩn API 35–36; giữ `targetSdk 36` để tránh Android 17 `ACCESS_LOCAL_NETWORK` ảnh hưởng `10.0.2.2` Emulator | TV1 | `DECIDED_V1` |

## 4. Pending/blocked

| ID | Hạng mục | Trạng thái | Điều kiện đóng |
|---|---|---|---|
| P-001 | GitHub usernames TV1–TV5 | `PENDING` | Xác nhận handle thật |
| P-002 | CODEOWNERS/branch protection | `PENDING` | Có handles, CI check names, quyền admin |
| P-003 | Firebase Cloud dev `uniflow-dev-9100d` | `BLOCKED` | Xác minh project/package/providers/region/billing/Rules |
| P-004 | Node runtime/dependency compatibility | `PENDING` | Đối chiếu `engines: node 22` với cảnh báo dependency yêu cầu Node >=24.12.0 |
| P-005 | Quy chế GPA/Conduct theo cohort | `PENDING` | TV4 xác minh quy chế |
| P-006 | Gemini model/quota/budget | `PENDING` | PoC và phê duyệt |
| P-007 | Opportunity sources/permission | `PENDING` | TV5 xác minh nguồn |
| P-008 | Google Meet API/OAuth/transcription | `PENDING` | Workspace permissions, OAuth, chất lượng tiếng Việt, quota, deletion |
| P-009 | Profile Rules/schema | `PENDING` | A05 và owner-only tests |
| P-010 | Project role Rules/Storage | `BLOCKED` | A06 contract và positive/negative tests |

## 5. Cập nhật register

Mỗi quyết định mới phải có ID, bối cảnh, lựa chọn, owner, ngày hiệu lực, tác động schema/API/Rules, migration/rollback và PR/evidence. Không xóa quyết định cũ; chuyển `SUPERSEDED` và ghi quyết định thay thế.
