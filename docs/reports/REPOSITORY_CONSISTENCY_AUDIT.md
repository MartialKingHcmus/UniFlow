# Repository Consistency Audit — UniFlow

Ngày 14/12/2026 · Phạm vi: kiến trúc, hợp đồng dữ liệu, Firebase, session, quy trình và tài liệu.

> Audit gốc đối chiếu workspace TV1 với develop tại `6ac66fb`. Bản công bố governance dựa trên `develop@969a91a`, đã có My Courses của TV2 qua PR #11. Các kết quả local, số liệu diff và tên script từ audit gốc dưới đây áp dụng cho snapshot ghi trong từng mục.

## A. Tổng quan

Kiến trúc Android và ownership nghiệp vụ nhìn chung nhất quán. Ba ranh giới quan trọng là **session độc lập theo UID**, **quyền trên dữ liệu project và file**, và **chuyển schema hiện tại sang đích v1.0**. Các mục này còn khoảng trống implementation hoặc kiểm chứng. Đặc biệt, login/logout trên Emulator chưa đủ để xác minh A không để lại dữ liệu, back stack hoặc listener cho B.

| Nguồn | Snapshot | Cách sử dụng |
|---|---|---|
| Product | Baseline v3.1 ở root | Phạm vi nghiệp vụ, 74 Feature ID, 25 màn hình |
| Workspace chính | `feature/tv1-academic@d77bbf0`, có thay đổi sẵn | Code, Rules CLASS và tài liệu thực có trên máy |
| Tích hợp GitHub | `origin/develop@6ac66fb`, `main@2bbe67f` | Nguồn đã merge. A02 vào qua PR #10 |
| Technical Governance v1.0 | [Manifest](../../MANIFEST.md), [Decision Register](../architecture/DECISION_REGISTER.md) | Nội dung thiết kế đã ghi là `DECIDED_V1`. Tài liệu tự quy định hiệu lực sau khi PR governance được merge. Bộ v1.0 ở workspace chưa nằm trong SHA develop đã kiểm tra |
| A03 | `fix/shared-development-environment@d2425b0` | Bootstrap và bằng chứng local, còn ở nhánh riêng |
| Nhánh thành viên | TV2 `48dd9db`, TV3 `adf7e2a`, TV4 `3bd552f`, TV5 P0 `a6c437f`, P1 `a1679ea` | Đối chiếu adapter, fixture, test và schema khác giữa các nhánh |

Trong phần audit gốc, “root” là workspace TV1 nêu trong bảng. Quyền quyết định theo loại câu hỏi. Baseline quyết định sản phẩm. ADR đã được duyệt quyết định kiến trúc. Governance đã được duyệt quyết định trách nhiệm và quy trình. Code và Rules ở SHA xác định cho biết hành vi hiện có. Báo cáo chỉ xác minh ca và môi trường đã ghi. Architecture policy không biến một adapter còn thiếu thành implementation. [Baseline](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md) · [Governance](../governance/README.md)

## B. Kiểm kê tài liệu

Đã đọc nội dung 221 tệp nguồn văn bản của workspace ban đầu, gồm 61 Markdown và 55 Kotlin. Đã đọc các tệp text dưới Android source, Firebase, Functions, docs và workflow trên bảy ref đối chiếu ở bảng trên. Bản inventory theo SHA-256, số dòng và ký hiệu nằm trong `build/repository-consistency-audit/` của workspace. Hai DOCX nguồn được đối chiếu qua bản text trích xuất đã lưu dưới [analysis](../analysis/README.md). Binary, dependency tải về và output sinh ra được loại khỏi inventory. Không có hai tệp Markdown trùng nội dung sau chuẩn hóa line ending tại thời điểm kiểm kê. Có các chủ đề trùng **ngữ nghĩa**, ghi ở mục F.

Nhóm tài liệu giữ tại vị trí gốc. Mục lục theo người dùng nằm ở [Product](../product/README.md), [Architecture](../architecture/README.md), [Governance](../governance/README.md), [Schema](../schema/README.md), [Security](../security/README.md), [Development](../development/README.md), [Roadmap](../roadmap/README.md), [Reports](README.md) và [Archive](../archive/README.md). Phụ lục liệt kê đường dẫn gốc và vị trí sau tổ chức.

## C. Kiến trúc và session

- **ALIGNED — stack và package.** Gradle include một `app`, Kotlin/Compose/Material 3, Navigation Compose. App shell ghép `academic`, `learning`, `project`, `performance`, `career`. Package `collaboration` và `progress` còn thư mục placeholder lịch sử. Quét import Kotlin workspace không thấy feature nhập implementation feature khác hoặc vòng phụ thuộc trực tiếp giữa feature.
- **PARTIALLY_ALIGNED — wiring và lớp dữ liệu.** `UniFlowApplication` khởi tạo `FirebaseServices`, feature wiring đưa repo vào ViewModel. `AcademicNavGraph` đọc UID và chọn adapter tại biên graph. Các màn TV1 gắn state vào ViewModel. Course/Semester mapper nằm trong shared Firebase adapter, nhưng projection TV2 và domain Model TV4 chưa có mapper được chốt sang shared contract. `DeadlineRules` và logic GPA đã tách khỏi UI. Ở `6ac66fb`, các placeholder Learning/Project/Career khác các nhánh feature có logic. Tại `969a91a`, TV2 My Courses đã merge với Fake repositories và UI evidence. Tích hợp dữ liệu dùng chung của Learning vẫn cần bằng chứng. [Minh chứng TV2](pr-evidence/index.html)
- **NOT_ALIGNED với session đích.** `AuthRepository` phát Loading/SignedOut/SignedIn. `MainActivity` dựng graph theo auth nhưng chưa có `SessionManager`, `SessionScope`, `SessionCoordinator` hay teardown quy định theo UID. `FirebaseAuthRepository`, adapter môn/học kỳ và Timetable có `awaitClose`, song cleanup từng Flow chưa chứng minh toàn phiên được giải phóng. `AuthScreen` giữ password trong `rememberSaveable` và bắt `Exception` chung. A03 ghi nhận cancellation khi màn Auth rời composition được log thành lỗi đăng nhập.
- **A → logout → B: NOT_VERIFIED.** A03 có smoke login, restore, logout, restart và hai account demo trên APK cùng hash. Chưa có kịch bản A tạo dữ liệu, quan sát cache/listener, logout rồi B kiểm tra toàn bộ state A không xuất hiện. Nhánh Career dùng UID fixture cố định và repository singleton in-memory. Nhánh Performance mở rộng chỗ dùng `FakePerformanceRepository.instance`. Cần đưa hai tình huống này vào nghiệm thu S-01–S-10. Lần audit tài liệu này chưa chạy Android/Emulator mới.

[Android app Gradle](../../android/app/build.gradle.kts) · [MainActivity](../../android/app/src/main/java/vn/hcmus/uniflow/MainActivity.kt) · [AuthScreen](../../android/app/src/main/java/vn/hcmus/uniflow/core/auth/AuthScreen.kt) · [RootNavGraph](../../android/app/src/main/java/vn/hcmus/uniflow/navigation/RootNavGraph.kt) · [Session Architecture](../architecture/SESSION_ARCHITECTURE.md)

## D. Kiểm toán data contract

`U` = `users/{uid}`. `P` = `projects/{projectId}`. ID trong cột path là document ID ổn định, UID lấy từ Auth khi dùng dữ liệu thật. `Timestamp` dành cho instant. Date-only giữ `YYYY-MM-DD` và ngữ nghĩa timezone. Các field đầy đủ, required/optional và schema migration được dẫn trong [schema index](../schema/README.md) và [migration plan](../schema/MIGRATION_PLAN.md). Bảng này ghi các điểm tương thích cần kiểm tra.

| Miền · producer → consumer | Path, ID và shape liên quan | Kotlin / repository / fixture | Quyền, lifecycle và khoảng trống | Bằng chứng / trạng thái |
|---|---|---|---|---|
| Auth/Profile · Core → cả nhóm | Firebase Auth UID. `U` là tài liệu user dự kiến. Profile fields và lifecycle còn P-009 | `AuthState`, `AuthRepository`, FirebaseAuth adapter thực. Profile repo vắng | Auth sign-in/sign-up/sign-out thực. Read/write document `U` bị deny. Auth UI lỗi chung, thiếu session disposal theo UID và typed errors | A03 auth smoke lịch sử. A→B với dữ liệu và Profile **NOT_VERIFIED** |
| Course/Semester · TV4 → TV1/2/3 | `U/courses/{courseId}`, `U/semesters/{semesterId}`. Code/name, credits, status, ngày kỳ, timestamp. `catalogCourseId` và timezone tùy chọn theo loại | `CourseRef`, `SemesterRef`, shared repo đọc và fake. TV2 có projection/course repo mock nội bộ, TV4 có domain model | Owner R/W. Rules chưa kiểm tra field, cùng UID ở reference hoặc khóa khi xóa. Ref hiện thiếu course code/credits và khoảng ngày kỳ. Chốt mapper và mutation owner qua A06 | Seed smoke lịch sử. Shared mutation, lỗi typed và compatibility dữ liệu cũ **PENDING** |
| Course Attempts · TV4 → GPA/Summary | `U/courseAttempts/{attemptId}` riêng mỗi lần học. `courseId`, `semesterId`, earnedCredits/gpaCredits, countsTowardGpa. Điểm 10/4/chữ tùy chọn | `CourseAttempt`, `PerformanceRepository`, fake. Nhánh TV4 thêm assessment/status/attempt number | Owner R/W, chưa validate types hoặc quan hệ. Model domain hiện có khác wire schema. Cần mapper, kiểm chứng cohort và quy tắc khi course bị xóa | Unit test GPA ở root/develop. TV4 PR có tests assessment riêng. Persistence **PENDING** |
| Event/Timetable · TV1 → Calendar/TV3/5 | `U/events/{eventId}`, interval `startAt/endAt` và timezone. CLASS local có stable source pair, weekday/minute/effective range/repeat. Temporal variants v1.0 là đích | `ClassSession`, mapper, local repo và `FirestoreTimetableRepository` thật ở TV1 local | Owner CRUD theo event validation. `validClassEvent` chỉ được thấy trên nhánh TV1 trong snapshot xét. Overlap check ở client có thể race. Compatibility giữ CLASS và đọc legacy interval | Root có unit/mapper + instrumentation test. 13 checks là script TV1, khác 10 trên baseline A01/A03 |
| Deadline · TV1 → Calendar/Dashboard/Reminder | Đích `U/deadlines/{deadlineId}`, `dueAt` hoặc `dueDate`, timezone, priority, completed, requestId, timestamp. Legacy enum DEADLINE nằm trong Events | `Deadline`, `DeadlineDraft`, `DeadlineRepository`, local in-memory lọc UID, dedup requestId trong phiên | Path mới mặc định deny. Kotlin chỉ giữ epoch ms, priority LOW/MEDIUM/HIGH và trạng thái UI dẫn xuất. Cần mapper date-only, stable retry qua restart, migration và rollback legacy | `DeadlineTest` tồn tại local. Firestore persistence **NOT_IMPLEMENTED** |
| Document/File · TV2 → TV3/4/5 | Personal `U/documents/{documentId}` và object thêm `/{fileName}`. Project đích `P/documents/{documentId}` và object tương ứng. Metadata scope/status/path/size/MIME | `DocumentRef`, `FileRepository.get`, fake. TV2 có fake DocumentRepository nội bộ và Web Upload placeholder | Personal owner R/W, object giới hạn size. Project client write deny. Thiếu owner-field/metadata validation, MIME enforcement, partial failure và retry/delete lifecycle. Dữ liệu legacy project trong user path cần inventory | Storage smoke 8 ca lịch sử. Upload thật/role/revoke **PENDING** |
| Project/Membership/Task · TV3 → TV1/2/5 | `P`, `P/members/{uid}`, `P/tasks/{taskId}`. Role OWNER/LEADER/MEMBER. Task TODO/IN_PROGRESS/REVIEW/DONE/BLOCKED. TV3 branch thêm `U/projectRefs/{id}`, operation receipts và soft-delete | Shared `ProjectSummary` repo/fake. TV3 branch có `FirebaseProjectRepository` và callable transactions. Root/develop còn placeholder | Root/develop member read bằng exists, client write deny. TV3 branch Firestore loại project deleted, Storage còn cần cùng revoke/soft-delete policy. Chốt `deleted` so với `status=ARCHIVED`, idempotency và visibility | `project-mvp-smoke.mjs` và validation tests ở TV3 branch. Chưa chạy lại trong audit |
| Academic Summary · TV4 → TV5 | Projection từ course attempts/conduct, nullable GPA/tín chỉ, complete và consent. Đích thêm year/semester | `AcademicSummary`, `AcademicSummaryRepository.getForOwner`, fake. Chưa có real Summary provider | Giữ unknown khác 0. Chốt projection theo kỳ, cohort, quyền tối thiểu và revoke trước khi chia sẻ | Unit test phép tính không chứng minh summary authorization. **PENDING** |
| Career/Opportunity/Application · TV5 → TV1 khi opt-in | `opportunities/{id}`, `U/applications/{id}`. Opportunity PENDING_REVIEW/APPROVED/REJECTED. Application SAVED/PREPARING/SUBMITTED/CLOSED. Branch thêm visibility và stage phụ | Models/mapper/validator, repo in-memory trên TV5 P0/P1, Root/develop Career placeholder | Approved public read, client write deny. Application owner R/W chưa validate fields. Local private opportunity và stage cần mapping trước persistence. Profile/Portfolio cần path, rules và UID thật | PR #8 có unit/ảnh lịch sử, P1 có evidence trên nhánh. Remote/security **NOT_VERIFIED** |
| Availability · TV1 → TV3 | Projection Free/Busy. Consent đích `U/sharingPreferences/availability`, enabled/updatedAt | `BusyInterval`, `Availability`, `AvailabilityRepository`, fake unknown/consent flags | Path consent chưa có allow riêng. Thiếu consent, thiếu data khác free. Cần authorize, revoke và thu hẹp interval theo range | **TARGET_ONLY** cho consent/persistence |
| Linked Event · TV3/TV5 → TV1 Calendar | Projection với `sourceType+sourceId`. TemporalKind/timezone và remove khi tắt sync/xóa nguồn là đích | `LinkedEvent` chỉ có `atEpochMs`. Shared fake. TV5 branch dùng source pair và biến date-only thành đầu ngày UTC | Chưa có adapter Calendar thật, chưa kiểm chứng project revoke. Chốt đủ kiểu thời gian và semantics refresh/delete để tránh duplicate hoặc lệch ngày | Test sync trên TV5 branch. Cross-feature **NOT_VERIFIED** |
| Notification · TV1/Core → các TV | `U/notifications/{notificationId}`, eventId dedup, type/entityId/createdAt/readAt, title/body đích | Chưa có `NotificationRepository`, FCM wiring hoặc dispatch thật | Owner read, mọi client write deny. Đích server-create/readAt-only sau khi có field allowlist, auth deep link và tests | Client-write deny có trong smoke. Dispatch **NOT_IMPLEMENTED** |

Nên giữ domain model riêng khi dùng làm projection, nhưng dùng một wire contract và mapper có chủ sở hữu cho cùng nguồn dữ liệu. [Shared models](../../android/app/src/main/java/vn/hcmus/uniflow/core/model/SharedContracts.kt) · [Shared repositories](../../android/app/src/main/java/vn/hcmus/uniflow/core/model/SharedRepositories.kt) · [Contract Matrix](../development/CONTRACT_MATRIX.md)

## E. Security và Firebase

- **Firestore.** Catch-all deny, owner scope cho các user subcollection và public read cho Opportunity APPROVED. Profile ở document user bị chặn. Với courses, semesters, attempts, documents và applications, owner predicate chưa xác minh đầy đủ type, required fields, immutable fields hoặc reference cùng owner. TV1 local có validation cho CLASS. Event validation ở `develop` kiểm tra dạng interval. Index configuration trống trên baseline kiểm tra. Chưa có bằng chứng cần composite index từ truy vấn đang triển khai.
- **Project và Storage.** Member read dựa trên sự tồn tại member document. Root/develop chưa có kiểm tra `ACTIVE/REVOKED` trong predicate. Project recursive read bao gồm cả subcollection, nên review tài liệu nội bộ theo resource và role trước khi đưa dữ liệu nhạy cảm vào đó. Branch TV3 kiểm tra soft-delete trên Firestore còn Storage cần phép thử cùng chính sách. Personal object cho owner tạo/sửa khi kích thước dưới 20 MiB. MIME, ràng buộc với metadata và lifecycle delete/retry còn thiếu. Project upload vẫn bị deny.
- **Functions, Notification và AI.** Exports tại root/develop yêu cầu Auth rồi trả `UNIMPLEMENTED` cho callable. Jobs opportunity/notification chưa có nghiệp vụ. Webhook trả 501. `GeminiClient` chỉ có adapter unavailable và interface. Có hai test cho validation chung. TV3 có callable thực nghiệm và test riêng trên branch. Kế hoạch chỉ ghi nhận server-side secret và authorization cần được xác minh trước khi kích hoạt.
- **Môi trường.** Debug tạo named Firebase app hướng `demo-uniflow` ở `10.0.2.2`, debug manifest loại default init provider. Release cần config đã duyệt. Các file config riêng máy và secret không được dùng làm nguồn audit. A03 Node 22 build/test đạt nhưng lockfile có transitive Realtime Database khai báo Node từ 24.12.0. Chính sách release vẫn cần review compatibility.
- **Evidence.** Firestore và Storage có **VERIFIED_LOCAL** cho ca và SHA lịch sử đã ghi ở A01/A03; cuộc audit này là static. Project role/revocation, Profile, cập nhật readAt của Notification và multi-device chưa nghiệm thu. **VERIFIED_CLOUD: chưa có**. Chưa xác minh Cloud revision, IAM, billing hoặc quyền deploy.

[Firestore Rules](../../firebase/firestore.rules) · [Storage Rules](../../firebase/storage.rules) · [Functions entrypoint](../../functions/src/index.ts) · [Security Policy](../security/SECURITY_POLICY.md)

## F. Sổ đối chiếu mâu thuẫn

| ID · phân loại | Hai nguồn và bằng chứng | Ảnh hưởng | Xử lý trong audit | Trạng thái |
|---|---|---|---|---|
| C01 · DOCUMENTATION_CONFLICT | ADR-001 UI trên TV1 `d77bbf0` ghi Pending. [A02](https://github.com/MartialKingHcmus/UniFlow/blob/6ac66fb/docs/architecture/ADR-001-android-ui.md) xác nhận stack. [ADR-001 v1.0](../architecture/ADR-001-android-architecture.md) dùng cùng số | Cao | Architecture index dẫn ADR A02 làm nguồn chính và tài liệu v1.0 làm hướng dẫn áp dụng | RESOLVED_IN_NAVIGATION |
| C02 · OWNERSHIP_CONFLICT | [A02 Ownership](https://github.com/MartialKingHcmus/UniFlow/blob/6ac66fb/docs/development/TEAM_OWNERSHIP.md) để Auth/Profile implementation pending. [v1.0 D-101](../architecture/DECISION_REGISTER.md) ghi TV1 | Cao | Giữ cả hai và tách hiệu lực theo merge. README ghi đúng vai trò Tech Lead đã xác nhận | PENDING_ADOPTION |
| C03 · SCHEMA_CONFLICT | [Events/Deadline đích](../schema/events-and-deadlines.md) và [Rules hiện tại](../../firebase/firestore.rules) khác path, type và temporal fields | Cao | Schema index gắn nhãn target. Giữ legacy docs và migration plan | PENDING_A06_A05 |
| C04 · SECURITY_CONFLICT | [Project active/revoked policy](../security/SECURITY_POLICY.md) và [member predicate](../../firebase/storage.rules) dựa vào tồn tại doc. TV3 branch có soft-delete phía Firestore | Cao | Ghi gap đồng bộ revoke và field auth. Giữ Rules hiện tại | BLOCKED_FOR_REAL_DATA |
| C05 · SECURITY_CONFLICT | [Session spec](../architecture/SESSION_ARCHITECTURE.md) yêu cầu state scoped theo UID. AuthScreen và các repo demo hiện chưa đạt bằng chứng đầy đủ | Cao | Liệt kê ca S-01–S-10 và bằng chứng cần có | NOT_VERIFIED |
| C06 · SCHEMA_CONFLICT | [Course schema](../schema/courses-and-semesters.md) có code, date, credits, status. [Shared DTO hiện tại](../../android/app/src/main/java/vn/hcmus/uniflow/core/model/SharedContracts.kt) tối giản. TV2/TV4 có model nội bộ riêng | Cao | Giữ projection cục bộ. Chốt wire mapping/owner và kiểm thử mọi consumer | PENDING_A06 |
| C07 · IMPLEMENTATION_CONFLICT | [Linked Event target](../schema/availability-linked-events-notifications.md) giữ date-only. TV5 branch chuyển thành đầu ngày UTC. Shared DTO chỉ có `atEpochMs` | Cao | Chốt temporal variant và update/delete/disable sync trước adapter Calendar | PENDING_A06 |
| C08 · OUTDATED_DOCUMENTATION | [Notification v0](../schema/notifications.md) mô tả broad user Rules. [Firestore Rules](../../firebase/firestore.rules) cho owner read, client write deny | Vừa | Thêm ghi chú thực tế vào tài liệu cũ và dẫn tài liệu đích | RESOLVED_IN_DOCS |
| C09 · ENVIRONMENT_CONFLICT | Firebase Foundation của TV1 `d77bbf0` khác flow fixture của [develop](https://github.com/MartialKingHcmus/UniFlow/blob/6ac66fb/docs/development/FIREBASE_FOUNDATION.md) và A03 | Cao | Development index và README nêu rõ script theo branch. Root TV1 chưa có demo writer, `scripts/local-dev.ps1` còn ở A03 | RESOLVED_IN_NAVIGATION |
| C10 · ENVIRONMENT_CONFLICT | [Node engine](../../functions/package.json) là 22. [Lockfile](../../functions/package-lock.json) có dependency yêu cầu từ 24.12.0 | Cao trước deploy | Giữ runtime. Kết quả Node 22 A03 không tự xác nhận compatibility mọi path | PENDING_P004 |
| C11 · IMPLEMENTATION_CONFLICT | [API](../api/README.md) mô tả callable và fallback. [Root Functions](../../functions/src/index.ts) là stub. TV3 branch có callable và projectRefs | Cao | Phân biệt contract/API target, root/develop stubs và code branch-only | PENDING_INTEGRATION |
| C12 · OUTDATED_DOCUMENTATION | [Source Reconciliation](../architecture/SOURCE_RECONCILIATION.md) ghi snapshot 13/12. Git hiện xác nhận A02 đã merge qua PR #10 | Vừa | Giữ báo cáo lịch sử. Mục lục và audit đưa trạng thái theo SHA mới | RESOLVED_IN_NAVIGATION |
| C13 · MISSING_DOCUMENTATION | Profile path trong [schema tree](../schema/README.md) có thể được đọc như subcollection. [Rules](../../firebase/firestore.rules) deny `U` và schema Profile còn P-009 | Vừa | Thêm ghi chú path/permission. Chờ profile contract | PENDING_P009 |
| C14 · DOCUMENTATION_CONFLICT | Đường dẫn từ docs README bị lặp `docs/`. Ba link meeting minutes trỏ anchor trước khi heading đổi | Vừa | Sửa link và thêm anchor tương thích, giữ baseline nguyên byte | RESOLVED_IN_DOCS |
| C15 · OUTDATED_DOCUMENTATION | [Quy trình A02](https://github.com/MartialKingHcmus/UniFlow/blob/6ac66fb/docs/development/GIT_WORKFLOW.md) phân biệt review manual và enforcement. GitHub public API báo `develop` chưa protected và required check list trống | Cao | Ghi snapshot API. CODEOWNERS vẫn chỉ có comment, danh sách account cần xác nhận | PENDING_A09 |
| C16 · SCHEMA_CONFLICT | [Document v1.0](../schema/documents.md) tách project metadata. [Rules](../../firebase/firestore.rules) owner R/W ở personal path và deny client write project. Legacy scope PROJECT có thể nằm ở user path | Cao | Giữ hai path theo phase. Inventory, dual read, authorize/revoke và rollback trước migration | PENDING_A06_A05 |
| C17 · IMPLEMENTATION_CONFLICT | [Task schema](../schema/projects-and-tasks.md) dùng status dự án/role target. TV3 branch dùng `deleted`, `projectRefs` và callable cho task | Cao | So khớp archive, mutation boundary, operation receipt và cascade trước PR integration | PENDING_A06 |

## G. Khoảng trống implementation

1. **A04.** Session coordinator, disposable state theo UID, back stack reset, listener teardown, typed errors và deep-link auth. Cần chạy A→logout→B có dữ liệu và cache thật trong Emulator. Phân biệt cancellation với lỗi truy cập.
2. **A06 rồi A05.** Chốt wire contract version, timezone, consent, membership và lifecycle metadata/object. Mở quyền sau smoke owner/outsider/wrong role/revoked, cả record legacy và record mới. Không thay schema trong PR audit.
3. **Các adapter còn thiếu.** Profile, course mutation, Deadline Firestore, File upload/retry/delete, summary có consent, Availability thật, Calendar projection, Career persistence và Notification. Giữ demo scope của các branch UI.
4. **A08/A09.** Callable cần resource authorization và idempotency, jobs/AI cần operational evidence, Functions cần compatibility Node 22. CI chưa có check Rules/Device bắt buộc. Phân biệt baseline local TV1 thiếu fixture writer và bản develop CI sinh fixture. Không gán required check lên path-filtered workflow trước khi có coverage.
5. **Cloud.** Tech Lead cần biên bản xác minh provider, region, billing, permission và revision đã deploy. Không suy từ JSON metadata hoặc local smoke.

## H. Nhật ký tổ chức tài liệu

- **Không dời file.** Giữ đường dẫn của baseline, handbook, bản v1.0 và báo cáo lịch sử. Bổ sung các index theo đối tượng sử dụng, giữ `docs/schema/` làm index dữ liệu thay vì tạo cây `docs/database/` trùng.
- **Entry point.** Root README trỏ Documentation Index và Contributing. `docs/README.md` giữ nguyên nội dung governance gốc, có thêm danh mục và quy tắc hiệu lực. Thêm index Product, Architecture, Governance, Development, Security, Roadmap, Reports và Archive.
- **Reconciliation.** Sửa relative link sai, bổ sung alias anchor meeting minutes, làm rõ Notification deny và addendum schema/source precedence. Decision Register giữ nguyên các ID và trạng thái gốc. Thêm ghi chú phạm vi hiệu lực và nơi tra bằng chứng.
- **Bảo toàn.** Không sửa baseline, code Android, Rules, Functions, CI runtime, schema vật lý, fixture hay dữ liệu. Giữ nguyên staged index và SHA đang mở. `UniFlow.zip` đã bị xóa ở working tree trước audit. A03 script và Firebase team handoff không xuất hiện trong root snapshot hiện tại. Index cung cấp đường dẫn đã xác minh theo branch. Bản kê thay đổi theo đường dẫn ở dưới.

## I. Pending Decisions

| Việc | Owner / điều kiện đóng |
|---|---|
| Hiệu lực v1.0 và bản ADR được dẫn | Khoa xác nhận PR và nội dung D-101–D-110 trong PR governance. A02 là phần đã merge. |
| Session, Profile và typed errors | Khoa/Core, các consumer. Cần S-01–S-10 và lifecycle/mapping test. |
| Ánh xạ schema và migrations | TV1/TV4 chốt Course, Deadline, Events. TV2/TV3 chốt project metadata, revoke và soft-delete. TV5/TV1 chốt date-only và source identity. |
| Quy chế học vụ, AI và nguồn cơ hội | TV4 xác minh cohort. Owner AI/TV5 xác nhận PoC, dữ liệu và permissions như Decision Register. |
| GitHub handles, review, CI và quyền admin | Các TV và Khoa xác nhận chính thức. Public API chưa thấy protection. Kiểm tra tên job sau khi bổ sung Rules, lint và device coverage. |
| Runtime/Cloud dev | Khoa xác thực revision, IAM, billing, providers, quota. Owner Functions chốt dependency compatibility. |

[Decision Register](../architecture/DECISION_REGISTER.md) · [Roadmap](../roadmap/README.md)

## J. Scorecard

| Nhóm | Phân loại | Căn cứ |
|---|---|---|
| Baseline và đường dẫn onboarding | ALIGNED | Giữ baseline, kiểm tra ID/màn hình và dẫn theo đối tượng |
| Android stack và module boundaries | ALIGNED | Cấu hình và app shell phù hợp A02 |
| Session theo UID và typed error | NOT_ALIGNED | Wiring chưa đạt thiết kế A04. A→B với dữ liệu chưa có bằng chứng |
| Contracts, schema, repository implementations | PARTIALLY_ALIGNED | Path đọc cơ sở có, nhiều đích v1.0 chưa có mapper/Rules/migration |
| Firestore, Storage và Functions | PARTIALLY_ALIGNED | Default deny/owner baseline và local smoke có giới hạn, role/revoke và callable vẫn còn gap |
| Ownership, workflow và enforcement | PARTIALLY_ALIGNED | A02 merge, v1.0 chưa áp dụng trên develop, CODEOWNERS/required checks chưa bật |
| Cloud và multi-device | NOT_VERIFIED | Chưa có revision hoặc kết quả kiểm thử trên môi trường được cấp quyền |

### Kiểm chứng tĩnh

- **Markdown và handbook.** Kiểm tra 402 liên kết Markdown nội bộ, không còn đường dẫn hoặc anchor hỏng. `python scripts/verify_site.py` đạt với 74 Feature ID, 25 màn hình và 43 asset được tham chiếu. Cả 74 ID khớp giữa Baseline v3.1 và các trang thành viên.
- **Source.** 55 tệp Kotlin khớp package với đường dẫn. Đã kiểm tra các path có Rules, hai path đích Deadline và sharingPreferences, validator CLASS và cấu hình indexes. Đã đối chiếu enum Opportunity, Application và Eligibility của nhánh Career với schema. Các sai khác về contract nằm ở mục D và F.
- **Diff của đợt audit gốc.** Thêm 10 tệp Markdown và cập nhật 6 tệp Markdown gồm Root README, Documentation Index, Decision Register và ba tệp schema. Không có file di chuyển hoặc xóa trong diff này. Hash 422 mục còn lại, HEAD và Git index đều khớp snapshot ban đầu. `git diff --check` toàn workspace báo bốn Markdown hard break đã có sẵn ở `documents.md` và `projects-and-tasks.md`. Các dòng do audit thêm không có trailing whitespace.
- **Runtime.** Kết quả lịch sử A01–A03, CI và PR chỉ áp dụng cho ca và revision đã ghi. Đợt audit chưa chạy Android, Firebase Emulator hoặc Cloud mới.

### Tách PR governance v1.0

- **Base.** PR bắt đầu trực tiếp từ `develop@969a91a` sau PR #11. Giữ ADR-001 A02 làm nguồn quyết định, hợp nhất hướng dẫn v1.0 và giữ F3.11, hướng dẫn fixture cùng ảnh TV2 đã có trong nhánh tích hợp.
- **Phạm vi.** [Manifest](../../MANIFEST.md) liệt kê 42 tệp tài liệu và PR template. Source Android/Firebase, Rules, Baseline v3.1, site/search/generator, báo cáo riêng, trang evidence đã merge và ZIP nằm ngoài diff.
- **Kiểm chứng của PR.** Kiểm tra liên kết Markdown, handbook, đích tìm kiếm, tham chiếu trong trang PR evidence, Feature ID và ownership. Audit runtime A01–A03 vẫn là bằng chứng lịch sử theo SHA và môi trường.

## Phụ lục — kiểm kê tài liệu và vị trí

Cột tra cứu ghi nhóm navigation mới. Tệp chỉ có trên TV1 hoặc trong stash được ghi theo snapshot gốc.

| Vị trí cũ → vị trí mới | Nhóm tra cứu |
|---|---|
| [.github/pull_request_template.md](../../.github/pull_request_template.md) → giữ nguyên | Contributing |
| [AUDIT_REPORT.md](../../AUDIT_REPORT.md) → giữ nguyên | Archive |
| [CHANGELOG.md](../../CHANGELOG.md) → giữ nguyên | Root/Contributing |
| [CHANGELOG_READINESS.md](../../CHANGELOG_READINESS.md) → giữ nguyên | Archive |
| [MANIFEST.md](../../MANIFEST.md) → giữ nguyên | Root/Contributing |
| [README.md](../../README.md) → giữ nguyên | Root/Contributing |
| [README_AUDIT.md](../../README_AUDIT.md) → giữ nguyên | Archive |
| [REPOSITORY_READINESS_REPORT.md](../../REPOSITORY_READINESS_REPORT.md) → giữ nguyên | Archive |
| `TIEN_DO_DO_AN_TV1.md` → stash TV1 | Reports |
| `UNIFLOW_FOUNDATION_2026-12-13.md` → báo cáo local trong stash | Reports |
| [UniFlow_Project_Scope_and_Development_Guide_v3.1.md](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md) → giữ nguyên | Root/Contributing |
| [backend/README.md](../../backend/README.md) → giữ nguyên | Archive |
| [docs/README.md](../README.md) → giữ nguyên | Product hoặc Documentation Index |
| [docs/UniFlow_Project_Scope_and_Development_Guide_v3.1.md](../UniFlow_Project_Scope_and_Development_Guide_v3.1.md) → giữ nguyên | Product hoặc Documentation Index |
| [docs/analysis/README.md](../analysis/README.md) → giữ nguyên | Product/Archive |
| [docs/analysis/do_an_extracted.txt](../analysis/do_an_extracted.txt) → giữ nguyên | Product/Archive |
| [docs/analysis/phan_tich_extracted.txt](../analysis/phan_tich_extracted.txt) → giữ nguyên | Product/Archive |
| [docs/api/README.md](../api/README.md) → giữ nguyên | Governance |
| [docs/architecture/ADR-001-android-architecture.md](../architecture/ADR-001-android-architecture.md) → giữ nguyên | Architecture |
| [docs/architecture/ADR-001-android-ui.md](../architecture/ADR-001-android-ui.md) → giữ nguyên | Architecture |
| [docs/architecture/ADR-002-shared-foundation-governance.md](../architecture/ADR-002-shared-foundation-governance.md) → giữ nguyên | Architecture |
| [docs/architecture/DECISIONS.md](../architecture/DECISIONS.md) → giữ nguyên | Architecture |
| [docs/architecture/DECISION_REGISTER.md](../architecture/DECISION_REGISTER.md) → giữ nguyên | Architecture |
| [docs/architecture/SESSION_ARCHITECTURE.md](../architecture/SESSION_ARCHITECTURE.md) → giữ nguyên | Architecture |
| [docs/architecture/SOURCE_RECONCILIATION.md](../architecture/SOURCE_RECONCILIATION.md) → giữ nguyên | Architecture |
| [docs/development/ACCEPTANCE_AND_EVIDENCE.md](../development/ACCEPTANCE_AND_EVIDENCE.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/CONTRACT_MATRIX.md](../development/CONTRACT_MATRIX.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/DEFINITION_OF_DONE.md](../development/DEFINITION_OF_DONE.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/DEFINITION_OF_READY.md](../development/DEFINITION_OF_READY.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/EMULATOR.md](../development/EMULATOR.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/ENVIRONMENT_POLICY.md](../development/ENVIRONMENT_POLICY.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/FEATURE_TEMPLATE.md](../development/FEATURE_TEMPLATE.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/FIREBASE_FOUNDATION.md](../development/FIREBASE_FOUNDATION.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/FOUNDATION_ROADMAP_A04_A05_A06.md](../development/FOUNDATION_ROADMAP_A04_A05_A06.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/GIT_WORKFLOW.md](../development/GIT_WORKFLOW.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/IMPLEMENTATION_CHECKLIST.md](../development/IMPLEMENTATION_CHECKLIST.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/PR_UI_EVIDENCE.md](../development/PR_UI_EVIDENCE.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/START_HERE.md](../development/START_HERE.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/TEAM_OWNERSHIP.md](../development/TEAM_OWNERSHIP.md) → giữ nguyên | Development hoặc Governance |
| `docs/development/TV1_PROGRESS.md` → TV1 `d77bbf0` | Development hoặc Governance |
| [docs/development/tv1-academic.md](../development/tv1-academic.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/tv2-learning.md](../development/tv2-learning.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/tv3-project.md](../development/tv3-project.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/tv4-performance.md](../development/tv4-performance.md) → giữ nguyên | Development hoặc Governance |
| [docs/development/tv5-career.md](../development/tv5-career.md) → giữ nguyên | Development hoặc Governance |
| [docs/reports/UniFlow_KeHoach_PhanCong_NhiemVu.html](UniFlow_KeHoach_PhanCong_NhiemVu.html) → giữ nguyên | Reports hoặc Archive |
| [docs/reports/pr-evidence/README.md](pr-evidence/README.md) → giữ nguyên | Reports hoặc Archive |
| [docs/reports/pr-evidence/index.html](pr-evidence/index.html) → giữ nguyên | Reports hoặc Archive |
| [docs/reports/test_write.txt](test_write.txt) → giữ nguyên | Reports hoặc Archive |
| [docs/schema/MIGRATION_PLAN.md](../schema/MIGRATION_PLAN.md) → giữ nguyên | Schema |
| [docs/schema/README.md](../schema/README.md) → giữ nguyên | Schema |
| [docs/schema/academic-events.md](../schema/academic-events.md) → giữ nguyên | Schema |
| [docs/schema/academic-performance.md](../schema/academic-performance.md) → giữ nguyên | Schema |
| [docs/schema/availability-linked-events-notifications.md](../schema/availability-linked-events-notifications.md) → giữ nguyên | Schema |
| [docs/schema/career-and-opportunities.md](../schema/career-and-opportunities.md) → giữ nguyên | Schema |
| [docs/schema/conventions.md](../schema/conventions.md) → giữ nguyên | Schema |
| [docs/schema/courses-and-semesters.md](../schema/courses-and-semesters.md) → giữ nguyên | Schema |
| [docs/schema/documents.md](../schema/documents.md) → giữ nguyên | Schema |
| [docs/schema/events-and-deadlines.md](../schema/events-and-deadlines.md) → giữ nguyên | Schema |
| [docs/schema/notifications.md](../schema/notifications.md) → giữ nguyên | Schema |
| [docs/schema/projects-and-tasks.md](../schema/projects-and-tasks.md) → giữ nguyên | Schema |
| `docs/schema/timetable-class-events.md` → TV1 `d77bbf0` | Schema |
| [docs/security/SECURITY_POLICY.md](../security/SECURITY_POLICY.md) → giữ nguyên | Security |
| [firebase/README.md](../../firebase/README.md) → giữ nguyên | Development |
| [gen_sections/README.md](../../gen_sections/README.md) → giữ nguyên | Archive |
| [index.html](../../index.html) → giữ nguyên | Root/Contributing |
| [members/tv1-academic.html](../../members/tv1-academic.html) → giữ nguyên | Product |
| [members/tv2-learning.html](../../members/tv2-learning.html) → giữ nguyên | Product |
| [members/tv3-project.html](../../members/tv3-project.html) → giữ nguyên | Product |
| [members/tv4-performance.html](../../members/tv4-performance.html) → giữ nguyên | Product |
| [members/tv5-career.html](../../members/tv5-career.html) → giữ nguyên | Product |
| [web-upload/README.md](../../web-upload/README.md) → giữ nguyên | Development |
| [web-upload/public/index.html](../../web-upload/public/index.html) → giữ nguyên | Development |

Hai bản DOCX nguồn giữ nguyên tại [requirements](../requirements/%C4%90%E1%BB%93%20%C3%A1n%20mobile.docx) và [analysis](../analysis/Ph%C3%A2n%20t%C3%ADch.docx). Chi tiết đọc qua các tệp text trích xuất vừa liệt kê.
