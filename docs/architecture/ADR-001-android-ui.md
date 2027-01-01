# ADR-001 — Android architecture and UI

> **Ghi chú cập nhật:** Kế hoạch hiện hành 25 nghiệp vụ đã chốt stack **Kotlin + Jetpack Compose + Material 3** trên Android native. Xem [quyết định UX & điều hướng hiện hành](../UNIFLOW_PLAN_CURRENT.html#ux) và [bảng thư viện đối chiếu Gradle](../UNIFLOW_ENGINEERING_V2.html#libraries-matrix). Nội dung bên dưới giữ lại ngữ cảnh quyết định trước đó.

**Status: Accepted for UniFlow engineering by Tech Lead Võ Minh Khoa in A02.** UniFlow keeps Kotlin, Jetpack Compose with Material 3, Navigation Compose, MVVM, the Repository Pattern, Kotlin coroutines, Flow/StateFlow and Firebase BaaS. One Gradle `app` module contains the existing feature packages. Baseline v3.1 remains the business scope. Any separate course-level UI requirement remains subject to confirmation.

## Package boundaries and dependency wiring

- `core/` owns shared Auth, Firebase initialization, cross-feature contracts and the Design System. Shared models and repository interfaces belong in `core/model/` when multiple features consume them. Feature-specific models, DTOs, use cases and implementations stay inside their feature.
- Dependencies flow from UI to ViewModel and repository/use case. Data implementations implement the relevant interface and encapsulate Firebase or local storage. Keep repositories unaware of composables and navigation. A feature may depend on shared interfaces in core. A feature and core may not import another feature's private implementation. Root navigation composes the public feature graph entry points.
- Wire dependencies in the application or feature navigation/container boundary. Reuse `FirebaseServices` for shared SDK instances, inject interfaces into ViewModels via standard factories and choose the real or demo implementation at the wiring boundary. Keep Firebase calls and fake selection out of composables. Use existing packages and simple manual wiring. Changes to modules or DI frameworks require a separate ADR and Tech Lead review.

## State, lifecycle and errors

- Scope a ViewModel to the appropriate navigation entry and its signed-in session. Keep user-specific state, jobs and subscriptions scoped to the authenticated UID. Logout or account change must dispose of the previous session's navigation state, listeners and transient feature state. Session restoration and account switching need verification. Keep passwords out of saved instance state.
- Launch screen work in `viewModelScope`, collect UI state with lifecycle awareness and remove SDK listeners when collection ends. A `callbackFlow` should release registrations in `awaitClose`. Propagate coroutine cancellation and avoid sending a canceled result into UI error state. Respect the lifetime of the owner of a write or listener.
- Model loading, success, empty and error states where applicable, with a retry or fallback where meaningful. Normalize SDK failures at the repository boundary and distinguish invalid input, unauthenticated access, permission denied, unavailable and accepted missing data. Confirm exact cross-feature error types in the contract. Keep errors actionable in UI and avoid secrets or private content in logs.

## Navigation and design

`MainActivity` gates the signed-in graph, and `RootNavGraph` registers `academic`, `learning`, `project`, `performance` and `career`. The Tech Lead owns route registration and shared navigation conventions. Each feature owns its destinations and back behavior. Deep links must validate parameters, resolve the current session and verify access to the target before displaying user data. Use the shared Material 3 theme and `core/designsystem/` components for common patterns.

These rules guide future changes. The current source and the A01 test results remain the evidence for implementation status. See [ownership](../development/TEAM_OWNERSHIP.md) and the [feature package template](../development/FEATURE_TEMPLATE.md).
