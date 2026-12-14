# Hướng dẫn áp dụng ADR-001 — Android Architecture and UI

- **Nguồn quyết định:** [ADR-001 đã được duyệt trong A02](ADR-001-android-ui.md). Tài liệu này hướng dẫn áp dụng ADR trong bộ v1.0.
- **Người quyết định:** Tech Lead — TV1.
- **Ngày xác nhận:** A02, 13/12/2026.
- **Lưu ý:** Yêu cầu UI riêng của học phần/giảng viên, nếu có, vẫn cần đối chiếu độc lập.

## 1. Bối cảnh

Workspace hiện tại sử dụng Kotlin, Jetpack Compose, Material 3, Navigation Compose và feature packages trong một Android app module. Chuyển sang XML hoặc tách module lúc này tạo chi phí migration nhưng không giải quyết blocker nghiệp vụ.

## 2. Quyết định

UniFlow giữ:
- Kotlin.
- Jetpack Compose + Material 3.
- Navigation Compose.
- MVVM + Repository Pattern.
- Kotlin Coroutines + Flow/StateFlow.
- Firebase BaaS.
- Một Gradle `app` module chứa các feature packages.

Không triển khai song song Compose và XML. Không thêm DI framework hoặc tách Gradle modules nếu chưa có ADR riêng và Tech Lead phê duyệt.

## 3. Package boundaries

```text
vn.hcmus.uniflow/
├── core/
│   ├── auth/
│   ├── firebase/
│   ├── model/
│   └── designsystem/
├── navigation/
└── feature/
    ├── academic/
    ├── learning/
    ├── project/
    ├── performance/
    └── career/
```

- `core/` chứa Auth/Session, Firebase initialization, shared models/contracts, design system và navigation conventions.
- Feature giữ domain model, use case, ViewModel, UI và repository implementation riêng.
- Feature được phụ thuộc interface trong `core/`.
- Feature không import implementation hoặc ViewModel nội bộ của feature khác.
- Core không chứa business logic riêng của từng feature.

## 4. Dependency flow

```text
Compose UI → ViewModel → Use case / Repository interface
           → Repository implementation → Firebase / Local data source
```

- Composable không gọi Firebase trực tiếp.
- Repository không phụ thuộc Composable hoặc Navigation.
- Firebase calls và lựa chọn Fake/Real implementation nằm ở wiring boundary.
- Dùng manual dependency wiring hiện có; không tự thêm framework DI.

## 5. State và lifecycle

- ViewModel scope theo navigation entry và session phù hợp.
- State, jobs và subscriptions gắn với Auth UID.
- Logout/account switch phải hủy listener, job và state phiên cũ.
- `callbackFlow` phải giải phóng listener trong `awaitClose`.
- Propagate `CancellationException`, không biến cancellation thành UI error.
- UI xử lý Loading, Success, Empty và Error khi phù hợp.
- Permission denied không được chuyển thành empty list.

## 6. Navigation

- `MainActivity` kiểm soát signed-in graph.
- `RootNavGraph` đăng ký `academic`, `learning`, `project`, `performance`, `career`.
- Tech Lead sở hữu Root Navigation và route registration.
- Feature owner sở hữu destination và back behavior nội bộ.
- Deep link phải kiểm tra session và resource permission trước khi render dữ liệu.

## 7. Hệ quả

**Tích cực:** giữ code hiện có, giảm circular dependency, hỗ trợ phát triển song song.

**Đánh đổi:** cần quản lý package boundary nghiêm túc; thay đổi Core cần review; một app module đòi hỏi ownership/PR discipline.

## 8. Điều kiện xem xét lại

Chỉ xem xét thay đổi khi có lý do như yêu cầu học phần, build time hoặc dependency không thể giải quyết trong cấu trúc hiện tại. Mọi thay đổi cần ADR mới.
