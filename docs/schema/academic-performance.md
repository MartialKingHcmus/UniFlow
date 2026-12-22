# TV4 — Academic Performance and Academic Summary

> **Schema nền v0 (lịch sử):** Chuẩn hiện hành xem **[SCHEMA_V2.md](SCHEMA_V2.md)** (TV4 `16–20`, `degreeAudits`, `equivalences`, `reportVersions`). Xem thêm [TV4](../../members/tv4-performance.html#scope-update).

- **Owner:** TV4.
- **Consumer:** TV5 theo user consent.
- **Trạng thái:** Schema summary đã có; GPA/Conduct rules còn pending xác minh.

## 1. Source of truth

Academic Summary suy ra từ:
- `users/{uid}/courses/{courseId}`.
- `users/{uid}/courseAttempts/{attemptId}`.
- Conduct records theo schema TV4 xác định.

Không tạo GPA source độc lập trong TV1 hoặc TV5.

## 2. AcademicSummary fields

| Field | Type | Ý nghĩa |
|---|---|---|
| `gpa` | number/null | GPA đã tính |
| `gpaScale` | number/null | Thang GPA |
| `earnedCredits` | number/null | Tín chỉ tích lũy |
| `gpaCredits` | number/null | Tín chỉ tính GPA |
| `academicYear` | string/null | Năm học |
| `conductScore` | number/null | Điểm rèn luyện |
| `semesterId` | string/null | Học kỳ |
| `complete` | boolean | Dữ liệu đủ kết luận hay chưa |

Unknown là null hoặc `complete=false`, không thay bằng 0.

## 3. Quy tắc tính

- `earnedCredits` và `gpaCredits` không đồng nghĩa.
- Course Attempts có ID riêng.
- Không hardcode quy đổi điểm hệ 10 sang hệ 4 khi chưa xác minh cohort.
- Không gọi kết quả là GPA chính thức nếu chưa xác minh quy chế.
- Conduct score/category phải theo quy định được xác nhận.
- TV4 cung cấp test data có expected result.

## 4. Consumer access

TV5 chỉ nhận trường tối thiểu cần cho eligibility/career guidance và khi user bật consent phù hợp. Không truyền bảng điểm chi tiết hoặc dữ liệu không cần thiết.

`AcademicSummaryRepository.getForOwner(uid)` hiện mới là khung. Cần xác định consent, typed error và incomplete data semantics trước integration thật.
