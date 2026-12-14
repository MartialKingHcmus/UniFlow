# UniFlow Technical Governance & Shared Foundation v1.0

**Ngày:** 14/12/2026 · **Người ban hành:** Tech Lead — TV1 · **Trạng thái:** Bộ quyết định kỹ thuật v1.0. Hiệu lực sau khi PR governance được merge.

## Documentation Index — bắt đầu tại đây

| Cần tìm | Điểm vào |
|---|---|
| Phạm vi, 74 Feature ID, 25 màn hình, đặc tả từng TV | [Product](product/README.md) |
| ADR đã duyệt, app shell, Session Architecture | [Architecture](architecture/README.md) |
| Ownership, shared contracts, security, Git/PR | [Governance](governance/README.md) |
| Firestore, Storage, schema đích và migration | [Schema](schema/README.md) · [Security](security/README.md) |
| Setup, Emulator, kiểm thử và deployment policy | [Development](development/README.md) |
| A04–A06 và tiêu chí nghiệm thu | [Roadmap](roadmap/README.md) |
| Audit theo SHA, tiến độ, ảnh minh chứng và lịch sử | [Reports](reports/README.md) · [Archive](archive/README.md) |

**Nguồn theo mục đích.** Baseline v3.1 quyết định sản phẩm. ADR và governance đã duyệt quyết định kiến trúc, ownership và quy trình. Code/Rules của đúng SHA quyết định hành vi hiện có. Báo cáo chỉ xác minh ca kiểm thử và môi trường đã ghi. Develop đã nhận A02. Governance v1.0 áp dụng theo điều kiện merge trong [ADR-002](architecture/ADR-002-shared-foundation-governance.md). Xem [Repository Consistency Audit](reports/REPOSITORY_CONSISTENCY_AUDIT.md).

`IMPLEMENTED` cần nêu SHA và scope code. `VERIFIED_LOCAL` và `VERIFIED_CLOUD` cần bằng chứng đúng môi trường. Các nhãn `DECIDED_V1`, `CONFIRMED` và `PROPOSED` nói về quyết định hoặc thiết kế. `DONE` theo Definition of Done và bằng chứng.

---

## 1. Mục đích

Bộ tài liệu này thống nhất cách nhóm thiết kế, phát triển, lưu trữ, bảo vệ và tích hợp dữ liệu giữa năm phân hệ UniFlow.

Mục tiêu:
1. Mỗi miền dữ liệu có owner và một nguồn sự thật.
2. Feature giao tiếp qua Shared Core contracts, không phụ thuộc implementation của nhau.
3. Authentication, session, Firestore và Storage có chính sách thống nhất.
4. Thay đổi shared phải có review và bằng chứng.
5. Đánh giá tính năng theo mức độ triển khai thực tế, không chỉ UI hoặc commit.

## 2. Phạm vi và nguyên tắc

- Baseline nghiệp vụ v3.1 tiếp tục là nguồn chính thức: **5 phân hệ, 25 màn hình nghiệp vụ, 74 Feature ID**.
- Giữ phân chia TV1–TV5 và ownership nghiệp vụ.
- Giữ Kotlin, Jetpack Compose, Material 3, MVVM, Repository Pattern và một Android app module.
- Firebase là Backend chính: Firebase Auth, Firestore, Storage và Cloud Functions.
- Không tạo Express backend độc lập.
- Không mở rộng AI, crawler, Meet API, thanh toán hoặc widget trước khi các luồng dữ liệu và phân quyền cốt lõi ổn định.
- Không thay đổi schema, Rules hoặc API chỉ bằng tài liệu. Implementation phải đi qua PR và test.

## 3. Trạng thái

| Trạng thái | Ý nghĩa |
|---|---|
| `CONFIRMED` | Đã xác nhận trong A02 |
| `DECIDED_V1` | Quyết định mới do Tech Lead ban hành trong v1.0 |
| `CURRENT` | Có trong mã nguồn/tài liệu tại SHA được ghi |
| `PROPOSED` | Thiết kế đích, chưa triển khai hoặc chưa nghiệm thu |
| `PENDING` | Còn thiếu quyết định, owner hoặc điều kiện |
| `BLOCKED` | Thiếu quyền, môi trường hoặc evidence |
| `VERIFIED_LOCAL` | Có bằng chứng ở local/Emulator |
| `VERIFIED_CLOUD` | Có bằng chứng ở Firebase Cloud được phê duyệt |
| `DONE` | Đạt DoD và có evidence ở đúng môi trường |

`CONFIRMED` về kiến trúc không có nghĩa implementation đã hoàn thành. Firebase là kiến trúc được xác nhận nhưng Cloud dev vẫn chưa được xác minh.

## 4. Cấu trúc

```text
docs/
├── architecture/
│   ├── ADR-001-android-architecture.md
│   ├── ADR-002-shared-foundation-governance.md
│   ├── DECISION_REGISTER.md
│   ├── SESSION_ARCHITECTURE.md
│   └── SOURCE_RECONCILIATION.md
├── development/
│   ├── TEAM_OWNERSHIP.md
│   ├── CONTRACT_MATRIX.md
│   ├── GIT_WORKFLOW.md
│   ├── FOUNDATION_ROADMAP_A04_A05_A06.md
│   ├── ACCEPTANCE_AND_EVIDENCE.md
│   ├── ENVIRONMENT_POLICY.md
│   └── IMPLEMENTATION_CHECKLIST.md
├── schema/
│   ├── README.md
│   ├── conventions.md
│   ├── courses-and-semesters.md
│   ├── events-and-deadlines.md
│   ├── documents.md
│   ├── projects-and-tasks.md
│   ├── academic-performance.md
│   ├── career-and-opportunities.md
│   ├── availability-linked-events-notifications.md
│   └── MIGRATION_PLAN.md
└── security/
    └── SECURITY_POLICY.md
```

## 5. Áp dụng trong các PR

1. Dùng [Git Workflow](development/GIT_WORKFLOW.md) và [Definition of Done](development/DEFINITION_OF_DONE.md).
2. Xác định milestone, owner và các contract liên quan.
3. Dẫn ADR, schema và permission evidence ở đúng SHA trong PR implementation.

Gói này không chứa thay đổi code hoặc Firebase Rules.

## 6. Nguồn và giới hạn rà soát

Căn cứ:
- `UniFlow-workspace-2026-12-13.zip`, gồm repository root và worktree A02/A03.
- `TIEN_DO_DO_AN_TV1.md`, cập nhật 13/12/2026.
- `UNIFLOW_FOUNDATION_2026-12-13.md`, cập nhật 13/12/2026.
- Baseline v3.1 và tài liệu schema, ownership, contract, Git, Firebase trong workspace.

Khi bản root và worktree khác nhau, xem [Source Reconciliation](architecture/SOURCE_RECONCILIATION.md). Repository root là bằng chứng hiện trạng của snapshot; bản sao worktree không tự động có nghĩa đã merge vào `develop`.

## 7. Quy tắc áp dụng

- Bộ tài liệu là chuẩn kỹ thuật chung sau khi governance PR được merge.
- Tech Lead quản lý shared architecture, contracts, Firebase config, Rules, Functions deployment và CI/CD.
- Feature owner chịu trách nhiệm nghiệp vụ, implementation, test và evidence.
- Khi phát hiện quyết định không khả thi, mở issue/PR đề xuất; không tự sửa contract hoặc Rules ngoài quy trình.
