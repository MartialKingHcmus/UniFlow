## Phạm vi

- Feature ID hoặc mốc Foundation:
- Thay đổi chính và tiêu chí nghiệm thu:
- File/package dùng chung và bên bị ảnh hưởng:
- Thay đổi schema, contract hoặc API:
- Ảnh hưởng bảo mật, quyền truy cập hoặc cấu hình môi trường:
- Thay đổi dependency:
- Giới hạn đã biết:
- Kế hoạch tương thích, migration hoặc rollback nếu áp dụng:

## Cách kiểm tra và kết quả

- Commit đã kiểm tra và môi trường (máy ảo, máy thật, Emulator hoặc CI):
- Lệnh và các bước để reviewer kiểm tra lại:
- Kết quả mong đợi, kết quả thực tế và link bằng chứng:
- Kiểm tra còn thiếu, bị chặn hoặc cần xác nhận thêm:

## Minh chứng

- **Có thay đổi UI:** Chụp màn hình app chạy từ code của PR. Cập nhật mục TV1–TV5 của mình trong `docs/reports/pr-evidence/index.html`, ghi màn hình, tính năng, commit và kết quả. Commit ảnh trong `docs/reports/pr-evidence/images/tvN/` cùng PR và dán link tới báo cáo trên nhánh PR và ghi tên mục cần xem. [Hướng dẫn minh chứng](https://github.com/MartialKingHcmus/UniFlow/blob/main/docs/development/PR_UI_EVIDENCE.md)
- **PR không đổi UI:** Ghi rõ phạm vi và đính kèm kết quả kiểm tra liên quan.

## Review

- Peer reviewer độc lập (khác tác giả):
- Tech Lead nếu đổi shared core hoặc hạ tầng:
- Producer và các consumer bị ảnh hưởng nếu đổi contract:

## Checklist

- [ ] Kiểm tra phù hợp với loại PR đã đạt trên commit đã nêu. Với PR tài liệu, ghi kết quả kiểm tra liên kết và phạm vi diff.
- [ ] Tiêu chí nghiệm thu, UI state và edge case áp dụng đã được kiểm tra.
- [ ] Thay đổi quyền, Rules và cách ly người dùng có bằng chứng allow/deny phù hợp.
- [ ] Config local, secret, thông tin xác thực và build output nằm ngoài commit.
- [ ] Thay đổi nằm đúng phạm vi. Contract, migration và rollback được ghi khi áp dụng.
- [ ] Minh chứng và tài liệu đủ để reviewer lặp lại kiểm tra.
- [ ] Đã có review theo quy trình trong `docs/development/GIT_WORKFLOW.md`.
