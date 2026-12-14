# Acceptance, Definition of Done and Evidence

## 1. Nguyên tắc

Một tính năng chỉ được nghiệm thu khi người dùng mở màn hình, thực hiện thao tác, hệ thống xử lý dữ liệu và trả kết quả đúng nghiệp vụ/quyền/trạng thái đã mô tả.

UI-only, Fake-only, placeholder Function hoặc screenshot mockup không phải feature hoàn chỉnh.

## 2. Implementation states

| Trạng thái | Tiêu chí |
|---|---|
| `UI_IMPLEMENTED` | Có màn hình/tương tác; dữ liệu có thể là fixture |
| `LOCAL_IMPLEMENTED` | Nghiệp vụ chạy với local repository/Emulator; có tests |
| `INTEGRATION_PENDING` | Chưa xác minh producer/consumer hoặc quyền liên phân hệ |
| `INTEGRATION_VERIFIED` | Luồng liên phân hệ chạy trên commit/environment đã ghi |
| `CLOUD_VERIFIED` | Đã xác minh trên Cloud project được phê duyệt |
| `DONE` | Đạt acceptance, tests, permissions, evidence và review |

Không dùng `DONE` cho UI prototype hoặc Fake Repository.

## 3. Mỗi màn hình phải mô tả

Feature ID/screen ID, actor/role, input, business rules, processing, output, Firestore/Storage source, permission, Loading/Empty/Success/Error, validation, persistence, test cases và evidence.

## 4. Definition of Ready

Feature slice Ready khi có:
- Feature ID, owner, priority và screen.
- Input/output.
- Business rules và acceptance criteria.
- Data contract hoặc fake boundary.
- Dependency đã xác định.
- Test plan.
- AI feature có manual fallback.
- Không phụ thuộc schema đang tranh chấp.

## 5. Definition of Done

- Build và relevant tests pass.
- Permission behavior đúng.
- Loading/empty/success/error state phù hợp.
- Validation và error handling có.
- Không hardcode secret.
- Contract liên phân hệ ổn định hoặc được review.
- PR có peer và owner review cần thiết.
- UI change có runtime screenshot từ PR build.
- PR ghi commands, commit SHA, environment và kết quả.
- Known limitations được công khai.

## 6. UI evidence

- Chụp từ app đang chạy, build từ commit PR.
- Thể hiện đúng màn hình và thao tác.
- Lưu tại `docs/reports/pr-evidence/images/tvN/`.
- Cập nhật member section trong báo cáo HTML.
- Commit ảnh và báo cáo trong PR.
- Mockup/ảnh commit cũ không thay thế runtime evidence hiện tại.

## 7. Data/security evidence

Ghi rõ Emulator hay Cloud, UID/role test (không ghi credential), operation, expected/actual result, Rules/Function revision và test output.

Rules pass trên Emulator chỉ chứng minh Rules được test trên Emulator snapshot đó; không chứng minh Cloud đã deploy đúng.
