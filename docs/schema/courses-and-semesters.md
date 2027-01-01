# TV4 — Semester, Course and Course Attempts

> **Schema nền v0 (lịch sử):** Chuẩn hiện hành xem **[SCHEMA_V2.md](SCHEMA_V2.md)** (`gradingPolicies`, `equivalences`, `null != 0.0`) và [TV4](../../members/tv4-performance.html#uf-16).

- **Owner:** TV4.
- **Consumers:** TV1, TV2, TV3; TV5 nhận Academic Summary theo consent.
- **Trạng thái:** Các path dưới đây đã có trong schema hiện tại; canonical producer/mutation ownership được chốt trong v1.0.

## 1. Semester

**Path:** `users/{uid}/semesters/{semesterId}`

| Field | Type | Required | Ghi chú |
|---|---|---:|---|
| `label` | string | Có | Tên học kỳ |
| `startDate` | `YYYY-MM-DD` | Có | Ngày bắt đầu |
| `endDate` | `YYYY-MM-DD` | Có | Ngày kết thúc |
| `createdAt` | Timestamp | Có | Server timestamp production |
| `timezone` | IANA string | Không | Timezone hiển thị |

Validation: `startDate <= endDate`; ID ổn định; không tạo semester trùng do khác cách viết label; chỉ owner UID được CRUD.

## 2. Course

**Path:** `users/{uid}/courses/{courseId}`

| Field | Type | Required |
|---|---|---:|
| `semesterId` | string | Có |
| `courseCode` | string | Có |
| `courseName` | string | Có |
| `credits` | number >= 0 | Có |
| `status` | `PLANNED/STUDYING/PASSED/FAILED` | Có |
| `createdAt` | Timestamp | Có |
| `updatedAt` | Timestamp | Có |
| `catalogCourseId` | string/null | Không |

Quy tắc:
- TV4 là producer và mutation owner.
- TV1/TV2/TV3 dùng cùng `courseId` và `semesterId`.
- Consumer không tạo bản sao Course/Semester.
- Course tham chiếu semester hợp lệ của cùng UID.
- Trước khi xóa Course phải xác định ảnh hưởng tới Timetable, Documents và Attempts.

## 3. Course Attempts

**Path:** `users/{uid}/courseAttempts/{attemptId}`

| Field | Type | Required |
|---|---|---:|
| `courseId` | string | Có |
| `semesterId` | string | Có |
| `earnedCredits` | number >= 0 | Có |
| `gpaCredits` | number >= 0 | Có |
| `countsTowardGpa` | boolean | Có |
| `score10` | number/null | Không |
| `score4` | number/null | Không |
| `gradeLetter` | string/null | Không |

- Mỗi lần học/thi lại là một attempt có ID riêng.
- Không dùng `courseId` làm ID attempt.
- Công thức GPA và quy đổi điểm phải chờ TV4 xác minh quy chế cohort.
- `earnedCredits` không mặc định bằng `gpaCredits`.
- Dữ liệu chưa có không được thay bằng 0.

## 4. Shared Kotlin contract

`CourseRef` hiện tại còn tối giản. Contract đích cần tối thiểu `courseId`, `semesterId`, `courseCode`, `courseName`, `credits`, `status`.

`SemesterRef` cần `semesterId`, `label`, `startDate`, `endDate` và `timezone` nếu có.

Không đổi DTO hiện tại cho đến khi PR shared contract được review và consumers được cập nhật.
