# Bắt đầu với UniFlow (Kế hoạch V2 — 25 nghiệp vụ)

> **Trạng thái V2:** Business Scope `LOCKED` · Implementation Specification `READY` · Technical PoC `PENDING` (0/7) · Product Acceptance `NOT READY`.

1. Đọc [Scope đã chốt (25 nghiệp vụ)](../UNIFLOW_SCOPE.md), [Kế hoạch hiện hành](../UNIFLOW_PLAN_CURRENT.html), [Đặc tả kỹ thuật V2](../UNIFLOW_ENGINEERING_V2.html) và **[Schema V2](../schema/SCHEMA_V2.md)** (chuẩn dữ liệu hiện hành).
2. Đọc bối cảnh chuyển đổi code thật sang V2 tại [Implementation Context](../reports/implementation-context/UNIFLOW_IMPLEMENTATION_CONTEXT.md), [Gap Matrix](../reports/implementation-context/UNIFLOW_V2_FEATURE_GAP_MATRIX.md) và [Transition Roadmap](../reports/implementation-context/UNIFLOW_V2_TRANSITION_ROADMAP.md).
3. Mở [Documentation Index](../README.md), [Android ADR](../architecture/ADR-001-android-ui.md), [Ownership Matrix](TEAM_OWNERSHIP.md), [Governance Index](../governance/README.md) và [Contract Matrix](CONTRACT_MATRIX.md). Năm feature package dùng chung một Android `app` Gradle module.
4. Chọn slice [Ready](DEFINITION_OF_READY.md), tạo nhánh từ `develop` mới nhất theo [Git workflow](GIT_WORKFLOW.md). Sử dụng package và public route của phân hệ mình; không import implementation chéo.
5. Thiết lập môi trường Android/Emulator theo [Firebase handoff](FIREBASE_TEAM_HANDOFF.md) và [Firebase foundation](FIREBASE_FOUNDATION.md). Trên Windows, chạy `.\gradlew.bat assembleDebug testDebugUnitTest` trong `android/`. Hướng dẫn Emulator chỉ phục vụ phát triển cục bộ v0, không thay thế PoC cloud/Supabase Edge.
6. Tái sử dụng code và interface hiện có trong `core/model/` và các nhánh đã đối chiếu; tách rõ mock/fixture khỏi production wiring. Xem tiêu chí hoàn thành tại [Definition of Done](DEFINITION_OF_DONE.md).

## Trang hướng dẫn riêng từng thành viên

- **TV1 — Võ Minh Khoa (`01–05`, Tech Lead & Shared Foundation):** [HTML V2](../../members/tv1-academic.html) · [Handoff](tv1-academic.md)
- **TV2 — Huỳnh Vĩnh An (`06–10`, Learning, Storage & Web Upload):** [HTML V2](../../members/tv2-learning.html) · [Handoff](tv2-learning.md)
- **TV3 — Nguyễn Quốc Nam (`11–15`, Project & Supabase Edge):** [HTML V2](../../members/tv3-project.html) · [Handoff](tv3-project.md)
- **TV4 — Trương Lê Vũ Hoàng (`16–20`, Performance & Degree Audit):** [HTML V2](../../members/tv4-performance.html) · [Handoff](tv4-performance.md)
- **TV5 — Trần Tiến Đạt (`21–25`, Career & Opportunities):** [HTML V2](../../members/tv5-career.html) · [Handoff](tv5-career.md)

Tài liệu lịch sử: [Baseline v3.1 (74 mã cũ)](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md) chỉ dùng để truy vết.
