# Minh chứng kiểm thử cho PR

Trong PR, ghi môi trường, các bước kiểm tra, kết quả mong đợi và kết quả thực tế. Với thay đổi UI, cập nhật mục của mình trong [trang minh chứng chung](../reports/pr-evidence/index.html) và commit ảnh cùng PR. Với thay đổi không tác động UI, ghi `Không thay đổi UI` và nêu lệnh test, kết quả hoặc link CI trong PR. Có thể ghi thêm kết quả kiểm thử của tính năng đó vào mục của mình dưới dạng văn bản.

Ảnh minh chứng UI phải do thành viên chụp khi chạy bản app được build từ code của PR trên máy ảo hoặc máy thật. Mockup trong `uniflow-assets/`, ảnh Figma và ảnh dựng lại chỉ dùng để tham khảo thiết kế. Ảnh từ app chạy với dữ liệu demo vẫn dùng được nếu báo cáo ghi rõ nguồn dữ liệu. Nếu chưa chạy được màn hình, ghi `Chưa kiểm tra` và lý do.

## Cập nhật báo cáo cùng PR

1. Build và chạy commit có thay đổi UI của PR. Lưu ảnh chụp các màn hình hoặc trạng thái chính vào `docs/reports/pr-evidence/images/tvN/`, ví dụ `images/tv1/f107-conflict-warning.png`. Kiểm tra ảnh trước khi commit để tránh lộ thông tin cá nhân. Chụp lại nếu code sau đó đổi hành vi mà ảnh đang minh chứng.
2. Mở `docs/reports/pr-evidence/index.html`, tìm `<section>` có `id` của mình (`tv1` đến `tv5`). Thêm một `<article>` cho mỗi màn hình hoặc tình huống cần ghi nhận. Ghi tên màn hình, mã và tên tính năng, SHA dùng để build, môi trường, thao tác và kết quả. Xóa dòng chưa có minh chứng khi mục của mình có báo cáo đầu tiên. Giữ các mục của thành viên khác để giảm xung đột khi nhiều PR cập nhật chung.
3. Mở `index.html` trong trình duyệt, bấm tên thành viên và kiểm tra ảnh. Commit `index.html` cùng ảnh trên nhánh PR rồi dẫn link file và ghi mục cần xem, ví dụ `TV1`. Reviewer xem thay đổi trong **Files changed**, hoặc checkout nhánh và mở HTML để xem bố cục.

```text
docs/reports/pr-evidence/
├── index.html
└── images/
    ├── tv1/
    ├── tv2/
    ├── tv3/
    ├── tv4/
    └── tv5/
```

### Mẫu mục báo cáo

Sao chép khối này vào mục của mình và thay phần trong ngoặc vuông bằng kết quả đã quan sát. Cập nhật cả `href` và `src` theo tên ảnh thật. Với mục chỉ có kết quả test, dùng `<article class="text-only">`, bỏ `<figure>` và ghi kết quả hoặc link CI.

```html
<article id="tv1-f107-conflict-warning">
  <figure>
    <a href="images/tv1/f107-conflict-warning.png">
      <img src="images/tv1/f107-conflict-warning.png" alt="[Trạng thái UI hiển thị trong ảnh]" loading="lazy">
    </a>
    <figcaption>[Điểm cần chú ý trong ảnh]</figcaption>
  </figure>
  <div>
    <h3>[Tên hoặc mã màn hình] · [Tên tình huống]</h3>
    <dl class="details">
      <div><dt>Tính năng</dt><dd>[Mã tính năng và tên]</dd></div>
      <div><dt>Commit và môi trường</dt><dd>[SHA, thiết bị, Android và nguồn dữ liệu]</dd></div>
      <div><dt>Các bước</dt><dd>[Thao tác để kiểm tra lại]</dd></div>
      <div><dt>Kết quả mong đợi</dt><dd>[Hành vi cần thấy]</dd></div>
      <div><dt>Kết quả thực tế</dt><dd>[Hành vi đã quan sát]</dd></div>
    </dl>
  </div>
</article>
```

## Tìm báo cáo sau khi merge

Sau khi merge vào `develop`, báo cáo chung tại cùng đường dẫn sẽ hiển thị các mục đã được nhập của cả nhóm. Báo cáo có trên `main` khi các thay đổi đó được đưa vào `main`. Nếu nhánh PR đã xóa, dùng đường dẫn trên nhánh đích hoặc **Files changed** của PR đã merge.

GitHub Pages hiện chỉ xuất bản những thư mục được liệt kê trong workflow và chưa xuất bản kho minh chứng này. Bản HTML vẫn mở offline từ bản checkout của repo.
