# UniFlow V2 — Bắt đầu tại đây

**LOCAL_READY / CLOUD_PENDING / NOT ACCEPTED.** Nhóm có thể phát triển local trên develop; Foundation chưa freeze. Phạm vi vẫn là 25 nghiệp vụ V2, chưa mở rộng UI hoặc TV1 trong checkpoint này.

| Tài liệu | Mục đích |
|---|---|
| [TEAM_SETUP.md](TEAM_SETUP.md) | Clone, toolchain, demo Emulator, seed và build |
| [ENVIRONMENT_MATRIX.md](ENVIRONMENT_MATRIX.md) | Mock/local/cloud, target và cấu hình |
| [SHARED_CONTRACTS.md](SHARED_CONTRACTS.md) | Source hiện có, producer/consumer và sign-off còn thiếu |
| [FIREBASE_RULES_GUIDE.md](FIREBASE_RULES_GUIDE.md) | Quyền local/Cloud, regression, compatibility và rollback |
| [EDGE_API_CONTRACT.md](EDGE_API_CONTRACT.md) | Files API, JWT/ACL, lifecycle và scope chưa hỗ trợ |
| [TEAM_OWNERSHIP.md](TEAM_OWNERSHIP.md) | Owner package/shared paths và reviewer |
| [CLOUD_DEPLOYMENT_RUNBOOK.md](CLOUD_DEPLOYMENT_RUNBOOK.md) | F0–F7, manifest và approval trước Cloud writes |
| [MASTER_ACCEPTANCE_CHECKLIST.md](MASTER_ACCEPTANCE_CHECKLIST.md) | Gate, evidence và điều kiện ACCEPTED |

Targets đã được Khoa xác nhận: Firebase uniflow-dev-9100d (Spark), Supabase uniflow-dev/xcktvpzqjcianiszpfvo, KorZ, eu-west-2. Xác nhận target không duyệt deployment candidate. Free plan, runtime IAM, key ACL và hosted acceptance phải được kiểm tra riêng.

Đọc [scope](../UNIFLOW_SCOPE.md), [schema V2](../schema/SCHEMA_V2.md), [đặc tả kỹ thuật](../UNIFLOW_ENGINEERING_V2.html), [Git workflow](GIT_WORKFLOW.md) và [quy tắc evidence](PR_UI_EVIDENCE.md). Contract chưa có consumer sign-off vẫn là bản review; không coi sự hiện diện của tài liệu là nghiệm thu.

| Thành viên | Nghiệp vụ | Hướng dẫn |
|---|---|---|
| Khoa — TV1 | 01–05; shared integration | [Academic](tv1-academic.md) |
| An — TV2 | 06–10; file lifecycle | [Learning](tv2-learning.md) |
| Nam — TV3 | 11–15; Project Edge | [Project](tv3-project.md) |
| Hoàng — TV4 | 16–20; Course/Semester/Summary | [Performance](tv4-performance.md) |
| Đạt — TV5 | 21–25; Career UID persistence | [Career](tv5-career.md) |

Hồ sơ checkpoint cũ chưa được công bố trong nhánh bàn giao này. Dùng SHA và kết quả CI của PR tương ứng để đối chiếu bằng chứng. Không deploy Firebase Functions/Storage hoặc bật Blaze.
