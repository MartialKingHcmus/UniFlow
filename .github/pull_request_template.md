## Mô tả thay đổi


## Cách kiểm tra và kết quả

- Môi trường kiểm tra (máy ảo, máy thật hoặc CI):
- Các bước để reviewer kiểm tra lại:
- Kết quả mong đợi và kết quả thực tế:

## Minh chứng

- **Có thay đổi UI:** Chụp màn hình app đang chạy từ code của PR. Cập nhật mục TV1–TV5 của mình trong `docs/reports/pr-evidence/index.html`, ghi màn hình, tính năng, commit và kết quả. Commit ảnh trong `docs/reports/pr-evidence/images/tvN/` cùng PR. Dán link đến file báo cáo trên nhánh PR và ghi tên mục cần xem. [Hướng dẫn minh chứng](https://github.com/MartialKingHcmus/UniFlow/blob/main/docs/development/PR_UI_EVIDENCE.md)
- **Không thay đổi UI:** Ghi `Không thay đổi UI` và đính kèm kết quả test phù hợp, ví dụ tên lệnh và kết quả hoặc link CI.

## Checklist

- [ ] Build thành công: `./gradlew assembleDebug` pass 100%
- [ ] Không lộ secret: không commit API key, SePay secret, google-services.json
- [ ] Code nằm đúng package phụ trách và các thay đổi dùng chung có owner liên quan review
- [ ] .gitignore chuẩn: không commit local.properties, .gradle/, build/
- [ ] Navigation toàn vẹn: không làm vỡ route của màn hình khác
- [ ] Schema nhất quán: không tự ý đổi tên field database dùng chung
- [ ] Đủ 4 UI state: Loading, Success, Empty, Error
- [ ] Nếu thay đổi UI, ảnh minh chứng được chụp từ bản app chạy chứa thay đổi của PR
- [ ] Có ít nhất 1 thành viên khác review
- [ ] PR có các bước kiểm tra, kết quả và minh chứng phù hợp để reviewer đối chiếu
