# Session Architecture — Auth, UID Isolation and Lifecycle

- **Owner:** TV1 — Tech Lead.
- **Trạng thái:** Target architecture cho A04; chưa được xem là triển khai đầy đủ.

## 1. Mục tiêu

Mỗi phiên đăng nhập chỉ truy cập và hiển thị dữ liệu của UID hiện tại. Khi logout hoặc đổi tài khoản, listener, coroutine, ViewModel state và navigation state của UID cũ phải kết thúc.

Firebase Auth là nguồn xác thực duy nhất. UID, không phải email, là identity key.

## 2. Thành phần

| Thành phần | Trách nhiệm |
|---|---|
| `AuthRepository` | Quan sát Firebase Auth state, sign-in/sign-out |
| `SessionManager` | Chuyển Auth state thành session state |
| `SessionScope` | Scope jobs/listeners/cache cho một UID |
| `SessionCoordinator` | Hủy scope cũ, clear state, khởi tạo scope mới |
| Root Navigation | Chọn signed-out/signed-in graph, reset back stack |
| Feature ViewModel | Thu thập dữ liệu trong session hiện tại |
| Repository | Query theo UID, chuẩn hóa lỗi |

## 3. State model đích

```text
BOOTSTRAPPING
  ├── Auth user = null ──> SIGNED_OUT
  ├── Auth user = UID A ─> SIGNED_IN(A)
  └── Auth/network error -> AUTH_UNAVAILABLE

SIGNED_IN(A)
  ├── logout ────────────> SIGNING_OUT -> SIGNED_OUT
  ├── account changes B -> REPLACING_SESSION -> SIGNED_IN(B)
  └── temporary network failure -> SIGNED_IN(A) + operation error
```

Không coi lỗi mạng tạm thời là logout. Phân biệt Auth state với khả năng truy cập dịch vụ.

## 4. Account switch

Khi UID đổi từ A sang B:
1. Ngăn request mới từ session A.
2. Cancel session job scope của A.
3. Hủy Firestore listener/callback registrations.
4. Đóng `callbackFlow` trong `awaitClose`.
5. Clear cache/state có dữ liệu A.
6. Xóa back stack signed-in graph cũ.
7. Tạo session scope B.
8. Khởi tạo feature data theo UID B.
9. Chỉ hiển thị dữ liệu sau khi kiểm tra quyền.

Logout thực hiện quy trình tương tự và kết thúc ở `SIGNED_OUT`.

## 5. Quy tắc implementation

- Không dùng singleton giữ mutable user data mà không có UID scope.
- Repository lấy UID từ session hiện tại hoặc kiểm tra UID truyền vào khớp session.
- Cache key phải chứa UID.
- Không chia sẻ StateFlow dữ liệu user giữa session.
- ViewModel không sống lâu hơn navigation/session scope.
- Listener phải detach rõ ràng.
- `CancellationException` phải được rethrow.
- Network, permission, not-found và unauthenticated phải phân biệt.
- Không log token, password hoặc private document content.

```kotlin
catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    // Map to typed repository/domain error.
}
```

## 6. Navigation

- Signed-out graph chỉ hiển thị màn xác thực.
- Signed-in graph chỉ khởi tạo khi có UID.
- Account switch reset back stack.
- Deep link kiểm tra session và resource permission trước khi render.
- Không giữ ViewModel/back stack UID A trong session UID B.

## 7. Test bắt buộc A04

| ID | Kịch bản | Kết quả |
|---|---|---|
| S-01 | A login, tạo dữ liệu | Dữ liệu gắn UID A |
| S-02 | A restart app | Auth session được khôi phục |
| S-03 | A logout | Listener/job/cache/navigation A được giải phóng |
| S-04 | B login | Không thấy dữ liệu A |
| S-05 | A login lại | Tải đúng dữ liệu A |
| S-06 | Auth Emulator dừng | Service error, không giả lập logout |
| S-07 | Network mất khi SignedIn | Không lộ dữ liệu UID khác |
| S-08 | Hủy Flow/ViewModel | Listener detach; cancellation không thành UI error |
| S-09 | Deep link tới project B không có quyền | Access denied |
| S-10 | Nhiều listener cùng UID | Tất cả đóng khi session kết thúc |

## 8. Trạng thái hiện tại

A03 đã ghi nhận login bằng tài khoản seed, khôi phục phiên sau khi mở lại app, logout và lỗi khi Auth Emulator dừng. Tuy nhiên, full listener/cache/navigation isolation theo A04 chưa được triển khai/nghiệm thu. Basic Auth smoke không thay thế S-01 đến S-10.
