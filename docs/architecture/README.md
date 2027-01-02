# Architecture

- **ADR-001 đã duyệt A02.** Kotlin, Compose/Material 3, MVVM, Repository, Flow và một Gradle `app` module. [ADR-001 trên develop](ADR-001-android-ui.md)
- **Áp dụng ADR-001.** [Hướng dẫn kiến trúc Android v1.0](ADR-001-android-architecture.md) diễn giải package boundaries, wiring và lifecycle theo quyết định A02.
- **Shared Foundation v1.0.** [ADR-002](ADR-002-shared-foundation-governance.md) và [Decision Register](DECISION_REGISTER.md) ghi các quyết định thiết kế v1.0, còn chờ merge bộ tài liệu. [DECISIONS](DECISIONS.md) giữ quyết định mở tại A02. [Source Reconciliation](SOURCE_RECONCILIATION.md) giải thích nguồn của bản v1.0.
- **Session.** [Session Architecture](SESSION_ARCHITECTURE.md) là thiết kế đích A04, gồm tiêu chí A → logout → B. [Audit](../reports/REPOSITORY_CONSISTENCY_AUDIT.md#c-kiến-trúc-và-session) ghi mức triển khai hiện tại.

Android nằm ở `android/app`. App shell đăng ký năm phân hệ dưới auth gate. Shared interfaces ở `core/model`, SDK wiring ở `core/firebase`. Các feature giữ domain, repository và UI nội bộ. [Ownership và review](../governance/README.md)
