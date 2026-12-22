# BÁO CÁO TIẾN ĐỘ ĐỒ ÁN UNIFLOW

**Ngày đối chiếu:** 21/12/2026, múi giờ Việt Nam (UTC+7).  
**Repository:** D:\UniFlow · [GitHub UniFlow](https://github.com/MartialKingHcmus/UniFlow).  
**Phạm vi:** Tiến độ sản phẩm, công việc riêng TV1–TV5, Shared Foundation, PR, bằng chứng kiểm thử, công việc local chưa tích hợp và các điểm còn vướng.  
**Tính chất:** Báo cáo hiện trạng; không phải biên bản nghiệm thu toàn bộ đồ án.

## 1. Kết luận điều hành: đồ án đang ở giai đoạn nào?

UniFlow đang ở **giai đoạn tích hợp P0 và ổn định sản phẩm sau Foundation**, đồng thời có một số chức năng P1 chờ review. Danh mục sản phẩm hiện ghi 74 Feature ID trên 25 màn hình thuộc năm nhóm TV; đây là phạm vi được lập tài liệu, chưa phải số chức năng đã hoàn thành. Đồ án đã vượt qua mức dựng skeleton: có Auth, điều hướng năm phân hệ, Firebase SDK dùng chung, nghiệp vụ và UI đáng kể, nhiều PR đã merge và có kiểm thử Emulator/Android cho những luồng cụ thể.

Tuy nhiên, **chưa đủ cơ sở xác nhận P0 toàn đồ án hoàn tất hoặc sẵn sàng nghiệm thu tích hợp**. Một số phân hệ vẫn dùng mock/in-memory; một số tính năng chỉ nằm ở local; Reminder, Calendar liên phân hệ, dữ liệu học vụ thật, File/Document lifecycle và Cloud còn thiếu triển khai hoặc bằng chứng.

### 1.1. Những mốc đã đạt

- Shared Foundation & Technical Governance v1.0 đã merge qua PR #14.
- Firebase Auth, Firestore, Functions và Storage SDK có wiring dùng chung; Storage Foundation đã merge qua PR #17.
- Timetable và phát hiện trùng lịch TV1 đã merge qua PR #19, sau khi xử lý legacy empty state và bổ sung bằng chứng.
- PR #20 đã đưa SessionCoordinator/SessionScope theo UID, reset đồ thị điều hướng và Rules CLASS/Deadline vào develop.
- PR #21 đã chuẩn hóa targetSdk 36; compileSdk hiện là 37 và minSdk là 24.
- Các PR P0 chính của TV2 (#11, #15), TV3 (#16), TV4 (#7, #12) và TV5 (#8) đã merge.
- Có bằng chứng Android thực tế cho Timetable, đổi tài khoản A → logout → B và Project MVP. Phạm vi từng lượt kiểm chứng được ghi riêng ở mục 8.
- Nhánh local product-readiness đã có thêm Deadline Firestore CRUD, Dashboard/Calendar cá nhân và UI chung; chưa push, chưa có PR.

### 1.2. Các giới hạn quyết định mức hoàn thành hiện tại

| Hạng mục | Kết luận hiện tại |
|---|---|
| Foundation SDK và app shell | Đã tích hợp trên develop; không đồng nghĩa mọi feature đã dùng dữ liệu thật |
| Cách ly phiên A04 | Đã có implementation và bằng chứng cho các luồng nêu trong PR #20; chưa chứng minh mọi repository/mock ở mọi phân hệ đã được chuyển đổi |
| Security A05 | Đã hoàn thiện một phần rõ ràng cho CLASS/Deadline và các quyền hiện hữu; chưa hoàn tất toàn bộ chương trình A05 |
| Contract A06 | Có tài liệu, interface và ownership; chưa có bằng chứng chốt và nghiệm thu toàn bộ producer/consumer |
| TV1 Timetable/Conflict | Đã merge, có test và ảnh runtime |
| TV1 Dashboard/Calendar/Deadline mới | Đã commit local; chưa có trong develop, Android runtime của Deadline còn bị chặn |
| TV1 Reminder | Chưa có luồng hoàn chỉnh được nghiệm thu |
| TV2 Library/Upload | Có UI/nghiệp vụ local; adapter Firebase thực tế chưa hoàn chỉnh, Viewer còn placeholder |
| TV3 Project | Có luồng Firestore/callable thực tế trên Emulator; Cloud write và tích hợp file/meeting còn tách riêng |
| TV4 Performance | Có tính toán và các màn P0; nguồn hiện tại vẫn là repository mẫu |
| TV5 Career | P0 đã merge; dữ liệu vẫn in-memory, liên kết thật chưa hoàn thành; P1 ở PR #18 |
| UI/appearance mở rộng TV3 | PR #22 đang mở, còn thiếu runtime evidence và review |
| Nghiệm thu toàn app / Cloud / nhiều thiết bị | Chưa đủ bằng chứng để xác nhận hoàn tất |

**Không quy đổi thành phần trăm hoàn thành tùy ý.** Số PR đã merge, số màn hình hoặc số unit test không phản ánh trực tiếp tỷ lệ acceptance criteria đã hoàn thành. Muốn công bố phần trăm cần một checklist thống nhất theo Feature ID, tiêu chí nghiệp vụ và môi trường nghiệm thu.

## 2. Baseline và cách đọc báo cáo

### 2.1. Mốc Git đã kiểm tra

| Đối tượng | SHA / trạng thái | Ý nghĩa |
|---|---|---|
| origin/develop | 6460d7ac8f6210a8a5a859447a3ef8d05ccf58f4 | Baseline tích hợp hiện tại sau fetch; merge PR #20 |
| Thời điểm commit develop | 17/12/2026, 22:34:13 +0700 | Thời điểm commit, không phải ngày lập báo cáo |
| develop local | 6460d7ac8f6210a8a5a859447a3ef8d05ccf58f4 | Ref đã đồng bộ với origin/develop; checkout ở build/develop-demo có WIP chưa commit |
| origin/main | 2bbe67f45f8e8cfa53ca79cfc9f5cd6dc80f97f6 | main chưa chứa toàn bộ tiến độ develop; chênh 100 commit thuộc develop, 0 commit riêng main |
| Branch tại thư mục gốc | feature/tv1-academic @ d77bbf0139f70073f9d7efa393f8359cf03105be | Nhánh TV1 cũ được bảo toàn; không phải bản tích hợp mới nhất |
| backup/tv1-academic-before-split-20261214 | d77bbf0139f70073f9d7efa393f8359cf03105be | Bản sao lưu TV1 trước tách |
| docs/shared-foundation-v1 | 17675fa740360840dc70e28ab07b6cfee94709b7 | Nhánh tài liệu Foundation đã merge |
| feat/product-readiness-ui-crud | 148b52a | Nhánh local đi trước develop 7 commit; không có remote branch cùng tên tại lúc đối chiếu |
| Stash được bảo toàn | stash@{0} @ ba899cc5de685d1e120b6ffec179d6e016f4d6ec | WIP trước khi tách Foundation/TV1 |

Đối chiếu HEAD ở thư mục gốc với origin/develop cho kết quả **7 commit riêng HEAD và 112 commit riêng develop**. Đây là lịch sử đã phân kỳ; không mô tả đơn giản là “chỉ trễ 112 commit” và không dùng reset để đồng bộ. Công việc mới đã được tách ở các worktree/branch khác nhau.

### 2.2. Bốn lớp tiến độ cần phân biệt

1. **Đã tích hợp:** nội dung có trong origin/develop tại SHA baseline.
2. **Đang review:** PR #18 và #22 trên GitHub; chưa có trong develop.
3. **Đã commit local:** nhánh product-readiness có 7 commit; chưa được chia sẻ bằng PR.
4. **Chưa commit:** WIP trong build/develop-demo và các tệp local khác; không gán test của baseline cho phần WIP này.

Trong báo cáo, “có implementation”, “build pass”, “Emulator Rules pass”, “Android SDK test pass”, “UI đã chụp ảnh”, “Cloud verified” là các mức bằng chứng khác nhau. Không thay thế mức này bằng mức khác.

### 2.3. Phương pháp đối chiếu và giới hạn

- Đã fetch origin, đọc refs/history và đối chiếu PR qua GitHub API.
- Đã đọc implementation quan trọng, tài liệu governance, báo cáo PR, XML test local và báo cáo product-readiness.
- Khi worktree có thay đổi chưa commit, dùng git show origin/develop:<path> để phân biệt source baseline với WIP.
- Lượt lập báo cáo này **không chạy lại Gradle, Emulator hoặc instrumentation**. Kết quả chạy ở mục 8 thuộc các lượt đã có, kèm SHA/phạm vi.
- Một số tài liệu roadmap được lập ngày 14/12 vẫn ghi A04 “chưa triển khai”. Trạng thái đó là lịch sử và đã được PR #20 vượt qua.
- GitHub API bị giới hạn quota ở bước lấy thêm chi tiết review PR #21. Trạng thái merged của #21 đã xác nhận trước đó; báo cáo không tự suy diễn approval chưa lấy được.
- Không truy cập nội dung stash, không checkout/reset/rebase/cherry-pick, không sửa source, không tạo PR, push hoặc merge trong lượt báo cáo.

## 3. Phần chung đã xử lý đến đâu?

### 3.1. Governance, kiến trúc và ownership

**Đã có:**

- Tài liệu phân biệt business ownership, technical ownership và producer/consumer.
- TV1/Khoa là Tech Lead và owner Firebase Foundation, shared core, môi trường tích hợp và chất lượng PR.
- Package riêng của năm thành viên; quy tắc không import implementation feature khác để tạo phụ thuộc chéo.
- Quy trình nhánh/PR/review, Definition of Ready/Done, yêu cầu evidence và xử lý thay đổi contract.
- Tài liệu contract matrix, schema hiện tại/mục tiêu, migration, quyết định kiến trúc và roadmap A04/A05/A06.
- PR #10 và #14 đã đưa governance vào develop.

**Còn thiếu hoặc cần duy trì:**

- CODEOWNERS trong tài liệu ownership vẫn được mô tả là cấu hình comment-only; không xem đây là cơ chế bắt buộc review đã hoạt động.
- Một số GitHub handle trong bảng ownership còn pending confirmation.
- Một số nội dung PROPOSED chưa trở thành quyết định contract/schema được tất cả producer/consumer chấp thuận.
- Cần cập nhật trạng thái roadmap sau #20/#21 để tránh tài liệu cũ tiếp tục nói A04 chưa được triển khai.
- Lịch sử review của một số PR đã merge còn CHANGES_REQUESTED ở commit cũ; không dùng trạng thái merge để kết luận mọi yêu cầu nghiệm thu đã được đóng.

### 3.2. A01, A02, A03, A04, A05, A06

| Mốc | Công việc đã thực hiện | Mức đánh giá hiện tại | Phần chưa khép kín |
|---|---|---|---|
| A01 — Readiness Audit | Audit repository, build, môi trường, Rules, contract và blockers | Mốc audit lịch sử đã thực hiện | Không phải chứng nhận toàn sản phẩm đã sẵn sàng |
| A02 — Architecture/Ownership | Chuẩn hóa architecture, vai trò, review shared, quyết định và handoff | Đã có trên develop qua governance | Các quyết định pending phải được chốt khi domain thật triển khai |
| A03 — Environment/Runtime | Bootstrap, fixture/demo, hướng dẫn local, bằng chứng chạy Auth; có branch fix/shared-development-environment | Baseline môi trường hiện đã có thêm nhiều cải thiện sau #16/#21 | Không coi nguyên branch A03 d2425b0 đã merge toàn bộ nếu chưa đối chiếu từng delta |
| Firebase Storage bổ sung | Dependency theo BoM, service dùng cùng FirebaseApp, reference theo UID, test SDK | Đã merge #17 | Adapter ứng dụng File/Document, project upload và Cloud là phạm vi khác |
| A04 — Auth/Session | SessionCoordinator, SessionScope, stale-event guard, hủy scope UID cũ, key(uid) reset navigation, safe-cast academic refs | Đã có implementation và evidence #20 | Cần mở rộng acceptance cho mọi consumer/cache/repository còn mock; Profile chưa hoàn thiện |
| A05 — Security/Rules | CLASS và Deadline validation/allowlist, ngày hợp lệ, createdAt bất biến; owner/deny và callable authorization hiện hữu | Hoàn thành một phần, không phải toàn A05 | Profile, schema validation các domain khác, Storage roles/revocation, notification và Cloud deployment |
| A06 — Contract Lock | Có interface, matrix, schema/migration proposal và ownership | Chưa có bằng chứng hoàn tất khóa contract toàn bộ | Chốt source of truth, stable IDs, lifecycle, consent, errors và consumer tests |

A04 và Storage SDK là hai phạm vi khác nhau. PR #17 không được tính là đã hoàn tất A04; PR #20 mới đưa phần session tương ứng vào develop.

### 3.3. Firebase Foundation hiện tại

**Initialization flow:**

UniFlowApplication → FirebaseServices.initialize → chọn một FirebaseApp theo môi trường → tạo Auth/Firestore/Functions cùng app → AuthRepository → SessionCoordinator; Storage được khởi tạo lazy từ cùng FirebaseApp khi cần.

**Các SDK và đường dùng chung:**

- Firebase Auth và FirebaseAuthRepository; AuthScreen và auth gate.
- Firestore và các read adapters Course/Semester; ProjectSummaryRepository.
- Firebase Functions SDK và callable Project.
- Firebase Storage SDK dưới BoM hiện có 34.19.0; không có bằng chứng phải nâng toàn bộ SDK trong nhiệm vụ này.
- personalDocumentStorageReference(documentId, fileName) lấy UID từ Auth và chỉ nhận từng path segment hợp lệ; path là users/{uid}/documents/{documentId}/{fileName}.
- Manual dependency wiring được giữ; có SDK không có nghĩa Document Library đã dùng SDK đó.

**Môi trường:**

| Biến thể | Hành vi theo source develop |
|---|---|
| Debug mặc định | demo-uniflow, Emulator |
| Debug Cloud | Chỉ bật chủ động bằng firebaseEnvironment=cloud; yêu cầu cấu hình project thật |
| Release | USE_FIREBASE_EMULATORS=false; dùng project/bucket cấu hình thật, có guard từ chối demo project |
| Host AVD | 10.0.2.2 |
| Host điện thoại qua USB | 127.0.0.1 khi chọn firebaseEmulatorHost tương ứng và cấu hình forwarding |
| Auth / Firestore / Functions / Storage | 9099 / 8080 / 5001 / 9199 |

Cấu hình Debug Cloud hiện là lựa chọn có chủ đích được tích hợp cùng TV3; không tiếp tục mô tả mọi Debug build đều bắt buộc Emulator. Release routing trên source cũng không thay cho một lần build, cài đặt và nghiệm thu Cloud thực tế.

### 3.4. A04: điều đã sửa và giới hạn còn lại

PR #20 có các điểm cụ thể:

- Trạng thái Bootstrapping/SignedOut/SignedIn; SignedIn giữ UID và SessionScope.
- Scope cũ bị cancel khi đổi UID hoặc sign out.
- Kiểm tra auth.currentUid() trước khi nhận SignedIn để bỏ auth event stale.
- MainActivity dùng key(currentState.uid) quanh RootNavGraph khi đăng nhập, tránh dùng lại navigation của UID cũ.
- ViewModel Timetable theo UID; LearningContainer được scope theo người dùng và nhận active UID provider.
- Academic reference mapper dùng safe-cast với dữ liệu Course/Semester malformed.
- Có unit tests session, instrumentation Timetable và 5 ảnh luồng A → sign out → B.

**Giới hạn:** global CareerServiceLocator và repository mẫu của Performance tại develop vẫn cho thấy A04 chưa đồng nghĩa mọi dữ liệu feature đã có vòng đời/persistence theo tài khoản. Nhánh local a990272 mới xử lý container/UID Career cho phiên demo; chưa được merge.

### 3.5. A05: quyền hiện có và các lỗ hổng về mức sẵn sàng

| Domain | Hiện trạng trên develop | Công việc cần tiếp tục |
|---|---|---|
| CLASS event | Có validation và field allowlist, kiểm tra khoảng thời gian/ngày, timestamps tùy chọn hợp lệ | Chạy regression khi schema thay đổi; kiểm soát ghi đồng thời đa thiết bị nếu yêu cầu chống trùng tuyệt đối |
| Deadline | Có validDeadline, allowlist, requestId, timestamp; update giữ createdAt | Nghiệm thu adapter/UI mới; chốt contract shared |
| Profile users/{uid} | Read/write đang deny | Cần schema, repository/UI, owner rules và tests |
| Course/Semester/Attempts | Owner access có sẵn | Chưa có validation đầy đủ tương đương CLASS/Deadline; cần TV4 chốt mutation model |
| Document/Application metadata | Owner read/write có sẵn | Cần field/state validation và lifecycle theo domain trước khi tuyên bố dữ liệu thật an toàn/hoàn chỉnh |
| Project Firestore | Client write bị deny; đọc theo membership và project chưa deleted; ghi qua callable | Bổ sung/duy trì authorization, revocation, stale-version và multi-account cases |
| Personal Storage | Owner read/delete; create/update yêu cầu file <20 MiB | Bổ sung evidence biên dung lượng, loại file và vòng đời metadata/object |
| Project Storage | Read theo tồn tại membership; write luôn false | Chưa mở upload; cần role/metadata/revocation/soft-delete tests |
| Notification | Owner read, client write deny | Chưa có readAt-only mutation và dispatch pipeline hoàn chỉnh |
| Opportunity | Đọc khi status APPROVED; client write deny | Provider, nguồn hợp lệ, ingest/upsert và chính sách dữ liệu còn thiếu |

**Điểm cần đối chiếu kỹ:** Firestore member() kiểm tra project.deleted != true, còn Storage member() hiện chỉ kiểm tra member document tồn tại. Đây là chênh lệch policy cần TV1/TV2/TV3 review trước khi nghiệm thu project-file access; báo cáo không khẳng định đã chạy một ca khai thác hay test revoke mới.

Không mở Rules rộng để giải quyết thiếu adapter. Project upload tiếp tục bị chặn đúng theo phạm vi Foundation.

## 4. Phần riêng từng thành viên

### 4.1. TV1 — Võ Minh Khoa: Academic Planner và Tech Lead

TV1 đang gánh hai luồng khác nhau: **nghiệp vụ Academic riêng** và **Foundation/tích hợp chung**. Khối lượng Foundation không thay thế các acceptance criteria Academic.

#### A. Academic đã có trên develop

- Timetable đọc/ghi Firestore theo UID.
- Xem theo học kỳ, ALL/WEEK/DAY; tạo/sửa/xóa CLASS với validation và trạng thái lỗi/thử lại.
- Phát hiện trùng lịch; PR #20 bổ sung đối chiếu xuyên học kỳ, hiển thị tên môn và retry state.
- Sửa legacy-only empty state: dữ liệu legacy hợp lệ vẫn được hiển thị ở phạm vi phù hợp, không báo rỗng sai.
- Legacy được đối xử read-only; không tự suy diễn recurrence hoặc ghi đè cấu trúc cũ.
- Counter ngày/phạm vi hiển thị được điều chỉnh; có regression cho trạng thái hiển thị.
- Có kiểm thử cross-user, dữ liệu malformed và ảnh runtime.
- PR #19 và follow-up #20 đều đã merge.

**Giới hạn chống trùng:** Mutex local + đọc Source.SERVER trước khi ghi giảm race trong client, nhưng không đảm bảo chống ghi đồng thời tuyệt đối giữa nhiều thiết bị. Nếu acceptance yêu cầu đảm bảo đó thì cần cơ chế server-side tương ứng.

#### B. Ma trận P0 TV1 theo tính năng

| Feature ID | develop hiện tại | Nhánh product-readiness local | Chưa hoàn tất |
|---|---|---|---|
| F1.01 Dashboard | Academic route chủ yếu mở Timetable; chưa có Dashboard hoàn chỉnh | Có overview và CTA đọc dữ liệu cá nhân | Runtime, đủ nguồn liên phân hệ và review |
| F1.02 Timetable | Đã có, đã merge và có evidence | Điều chỉnh header dùng chung | Multi-device/Cloud và course producer thật theo contract |
| F1.04 Calendar | Chưa có điểm vào Calendar hoàn chỉnh trong Academic graph | Có ngày/tuần/tháng từ CLASS + Deadline cá nhân | Career LinkedEvent, Project/MEETING/EXAM, consent và quyền |
| F1.05 Deadline | Có Rules nhưng chưa có CRUD UI/repository được nối vào Academic graph | Có FirestoreDeadlineRepository và CRUD UI | Android SDK/UI acceptance còn bị ANR chặn; chưa push/PR |
| F1.07 Conflict detection | Nằm trong Timetable, đã merge | Giữ nghiệp vụ hiện có | Nếu yêu cầu mạnh: concurrency nhiều thiết bị |
| F1.11 Reminder | Chưa có luồng hoàn chỉnh được nghiệm thu | Báo cáo local vẫn ghi còn lại | Scheduler, permission thông báo, chống trùng, cancel/reschedule |

TV1 có **6 Feature ID P0**, không phải “5 tính năng P0”. Năm màn hình thiết kế là cách nhóm UI; F1.07 dùng chung luồng Timetable. Màn Smart Study/Exam Planner F1.08/F1.09 thuộc P1, không dùng để bù phần P0 còn thiếu.

#### C. Công việc chung TV1 đã xử lý

- Audit/readiness và đối chiếu branch/commit, tách Foundation khỏi code Academic.
- Governance/ownership và tài liệu Foundation.
- Storage SDK Foundation, kiểm soát cùng app/UID/path.
- Review các PR shared và phối hợp producer/consumer.
- Session UID isolation và Rules CLASS/Deadline qua #20.
- Chuẩn môi trường Android SDK qua #21.
- Tổng hợp evidence, sửa theo peer review và bảo toàn lịch sử TV1/stash.
- Nhánh local cải thiện UI/CRUD và audit mức sẵn sàng sản phẩm.

**Cần làm tiếp:** ưu tiên đóng P0 Academic và điều phối contract/integration; không nhận thay toàn bộ adapter nghiệp vụ của TV2–TV5.

### 4.2. TV2 — Huỳnh Vĩnh An: Learning & Document

#### Đã tích hợp

- PR #11: My Courses với dữ liệu mock, tìm kiếm/bộ lọc và điểm điều hướng.
- PR #15: Document Library theo môn, tìm/lọc/sắp xếp, đổi tên/xóa.
- Chọn file qua Android SAF; validation, tiến độ upload, cancel/retry.
- Lớp FileRepository/storage abstraction, UploadState/errors và fake implementation.
- Điều chỉnh lỗi coroutine/retry và test xóa bất đồng bộ theo review.
- LearningContainer theo UID trong đồ thị đã tích hợp, thay vì xem toàn bộ Learning là mock không có ranh giới phiên.
- Giới hạn upload hiện đã là **nhỏ hơn 20 MiB**, tương thích Storage Rules. Mô tả cũ “25 MiB” không còn phản ánh DocumentLimits tại develop hiện tại.

#### Nguồn dữ liệu thực tế

LearningDataMode hiện chọn MOCK. Nhánh FIREBASE trong LearningContainer cho CourseRepository/DocumentRepository/LearningRepository/FileRepository vẫn có NotImplementedError. Metadata fake và bytes cache không phải upload/download Firebase đã nghiệm thu.

#### Còn thiếu

- Firebase adapters và vòng đời metadata/object: upload → ready, retry cùng ID, xử lý thất bại nửa chừng, rollback/cleanup.
- Document Viewer đang mở placeholder; cần tải theo quyền và render theo loại file.
- Notes chưa có route/luồng hoàn chỉnh trong audit hiện tại.
- Web Upload chưa có bằng chứng end-to-end hoàn chỉnh trong phạm vi đã kiểm tra; cần TV2 bàn giao riêng theo F2.04.
- Chốt một API File/Document dùng chung và mapping DocumentRef để tránh consumer dùng nhầm abstraction cũ/mới.
- Tích hợp Course/Semester thật từ TV4; file evidence cho TV4/TV5; project file phải chờ policy TV3/TV1.
- Nhánh local product-readiness có guard không xóa tài liệu đang được tham chiếu; chưa merge nên không tính là baseline hiện tại đã có guard mới.

**Đánh giá:** UI/domain local có tiến độ rõ; kết nối dữ liệu và vòng đời file là blocker tích hợp chính.

### 4.3. TV3 — Nguyễn Quốc Nam: Project & Team

#### Đã tích hợp qua PR #16

- Project create/edit/delete, mô tả, course reference và deadline.
- Owner/Leader/Member, invite/join request, duyệt/từ chối và quản lý thành viên.
- Phân công thủ công, task detail/checklist/priority, năm trạng thái Kanban.
- Milestone và dashboard tổng hợp.
- Android đọc Firestore; mutation qua projectCommand/callables với authorization, transaction/idempotency và version checks.
- ProjectSummaryRepository đọc users/{uid}/projectRefs do server duy trì.
- Auth/Google Sign-In, Settings, locale/theme và môi trường Functions được tích hợp trong shared scope đã review.
- Bản sửa review đã bỏ thay đổi không cần thiết vào package thành viên khác và bổ sung runtime evidence.

#### Bằng chứng đáng chú ý

PR16_REVIEW_FIXES.md ghi 1 runtime integration +16 regression instrumentation tests đạt trên AVD, cùng 16 ảnh, 58 Project Emulator checks và các kiểm tra build/unit/Functions. Phân biệt đây là kết quả lượt #16 với các bản local/PR sau.

#### Còn thiếu/chờ riêng

- Attachment/Project Storage chưa mở write.
- Calendar/availability/linked events với TV1 chưa có chứng nhận tích hợp chung.
- Meeting/AI/transcript và các P1/P2 phải nghiệm thu theo contract riêng.
- Cloud Project write chưa được chứng minh đầy đủ bằng baseline báo cáo này. Tài liệu Cloud lịch sử từng ghi projectCommand HTTP 404; đó là quan sát lịch sử, không phải truy vấn Cloud mới ngày 21/12.
- PR #22 mở rộng workspace/theme/profile/avatar chưa merge.
- Upload avatar trong #22 cần Android SDK end-to-end evidence; 15 HTTP Storage Rules checks không thay cho SDK flow.

**Đánh giá:** Project có đường dữ liệu Firebase/callable thực tế tốt hơn các phân hệ còn mock, nhưng không đồng nghĩa mọi P1, Cloud và quyền file đã hoàn tất.

### 4.4. TV4 — Trương Lê Vũ Hoàng: Academic Performance

#### Đã tích hợp

- GPA calculator và unit tests; Goal Simulator, Conduct Score qua các PR trước.
- PR #12: Roadmap, Course Results và Graduation Progress, kèm UI evidence.
- Các màn hiện có: lộ trình, điểm môn, mô phỏng mục tiêu, rèn luyện, tiến độ tốt nghiệp.
- Bản sửa 9f01d65 tách earned credits với GPA logic theo phạm vi review; không tiếp tục coi #12 còn mở.
- CourseRepository/SemesterRepository/AcademicSummary là các contract quan trọng TV4 sở hữu về nghiệp vụ.

#### Còn thiếu

- FakePerformanceRepository vẫn là nguồn dữ liệu đang được dùng; chưa có persistence thật theo UID cho nhập liệu cá nhân.
- Chưa có bằng chứng hoàn tất canonical producer Course/Semester/Attempts và adapter để TV1/TV2/TV3 cùng dùng nhất quán.
- AcademicSummary dùng cho Career eligibility phải phân biệt dữ liệu mẫu, unknown và dữ liệu đã được người dùng đồng ý chia sẻ.
- Quy tắc cohort/curriculum, retake/GPA, credit accumulation và rubric ĐRL cần nguồn/phiên bản được xác nhận, không chỉ đúng theo fixture.
- Chứng từ minh chứng phụ thuộc FileRepository TV2.
- Cần nghiệm thu đổi tài khoản, restart/persistence và input/error cases trên adapter thật.

**Đánh giá:** tính toán và UI P0 đã tích hợp; data producer/persistence và tính chính thức của policy vẫn là công việc mở.

### 4.5. TV5 — Trần Tiến Đạt: Career & Opportunities

#### P0 đã merge qua #8

- Career Explorer, mục tiêu, kỹ năng và JD nhập thủ công.
- Cổng cơ hội, tìm/lọc/lưu/import thủ công.
- Theo dõi hồ sơ, checklist và trạng thái.
- Portfolio riêng tư và chứng chỉ ở mức dữ liệu local.
- Sửa Calendar consent: application mới luôn syncToCalendar=false; deadline không tự cấp consent.
- Regression theo Flow cho bật/tắt/bật lại, rút event và xóa hồ sơ đang opt-in.
- 19 ảnh P0 sau Foundation/App Shell; candidate fb34956 có CI xanh.

#### Giới hạn develop hiện tại

- CareerServiceLocator vẫn là object chứa InMemoryCareerDataSource; ViewModel còn default UID phát triển.
- UI consent/producer test đạt không có nghĩa Calendar TV1 đang nhận và cập nhật sự kiện thật.
- FileRepository và ProjectSummaryRepository trong Career còn fake.
- Portfolio “riêng tư” trong in-memory không phải bằng chứng Rules/persistence Cloud.
- Local a990272 đã chuyển container theo navigation entry và inject Auth UID cho demo; chưa merge, chưa có persistence qua đóng app.

#### P1 đang ở PR #18

Skill Gap, Career Roadmap/Progress, Eligibility và Recommendation/Smart Filter đã có code/test và 17 ảnh máy thật được mô tả trong PR. Tuy nhiên học vụ vẫn là fixture; consumer thật với TV4/TV1/TV2/TV3 chưa được xác nhận.

**Đánh giá:** P0 UI/domain đã merge và blocker opt-in đã được xử lý; dữ liệu thật, session isolation toàn phần và cross-feature integration vẫn phải làm tiếp.

## 5. Tình trạng Pull Request trên GitHub

Đối chiếu danh sách PR qua GitHub ngày 21/12/2026. Có **19 PR đã merge, 2 PR đang mở, 1 PR đóng không merge** trong danh sách #1–#22.

| PR | Trạng thái | Nội dung và nhận xét |
|---|---|---|
| #22 | **Open**, head 2c4be04, base develop | TV3 P1 workspace/theme/profile/avatar. CI build và Android build/test xanh; 15 Storage Rules HTTP checks ghi trong mô tả. Mergeable clean theo GitHub tại lúc tra cứu. Chưa có review ghi nhận. Thiếu ảnh runtime từ build PR hiện tại và kiểm tra upload avatar qua Android Storage SDK. Cần Tech Lead review vì chạm shared core, navigation, Rules. |
| #21 | Merged | Android toolchain; targetSdk 36, compileSdk 37. |
| #20 | Merged | A04 Session/UID isolation, A05 CLASS/Deadline Firestore Rules và Timetable follow-up. |
| #19 | Merged | Timetable/conflict detection TV1. |
| #18 | **Open**, head f6d7220, base develop | TV5 P1 Skill Gap, Roadmap, Eligibility, Recommendation. CI checks xanh; mergeable clean theo GitHub; 49 files theo mô tả. Chưa có review được ghi nhận. Branch chưa đồng bộ các thay đổi #19–#21 vào base mới nhất tại thời điểm so sánh (develop 69 commits ahead, branch 8 commits ahead). Cần đồng bộ develop, chạy lại checks và xin review TV1/TV4 cho AcademicSummary, TV1 cho LinkedEvent. |
| #17 | Merged | Firebase Storage SDK Foundation. |
| #16 | Merged | TV3 Project MVP, Project callable, sign-in/settings; sửa theo review và có runtime evidence. |
| #15 | Merged | TV2 Document Library/mock upload và FileRepository abstraction. |
| #14 | Merged | Shared Foundation & Technical Governance v1.0. |
| #13 | Closed, không merge | PR TV2 trước; được thay bằng PR #15. |
| #12 | Merged | TV4 Roadmap, Course Results, Graduation Progress. |
| #11 | Merged | TV2 My Courses mock. |
| #10 | Merged | Governance/ownership. |
| #8 | Merged | TV5 Career P0; đổi Calendar sync sang opt-in OFF, thêm regression tests và ảnh P0 theo phản hồi. |
| #7 | Merged | TV4 GPA/goal/conduct. |
| #1–#6, #9 | Merged | Repository/feature nền trước đó. Một số PR nhắm main; develop hiện đi trước main 100 commit. |

### 5.1. Nhận xét cụ thể PR #22

- PR mô tả 110 files và đã merge develop 6460d7a vào nhánh tại commit 5c3abc7; head tài liệu hiện là 2c4be04.
- Kiểm tra GitHub ghi mergeable=true, mergeable_state=clean; đây là kết quả tính xung đột ở thời điểm API trả về, không xác nhận review nghiệp vụ hoặc UI acceptance.
- Checks thấy được: Android Build & Test success, build success; deploy documentation bị skipped.
- Mô tả PR ghi assembleDebug, testDebugUnitTest, lintDebug và compile instrumentation APK đạt; 15 Storage Rules checks đạt. Instrumentation không chạy trên thiết bị.
- Chưa có screenshot từ candidate sau merge develop; ảnh cũ không đại diện cho UI của PR mới.
- Chạm MainActivity, RootNavGraph, theme, Project, Academic, Career, Learning, Performance, Settings, Storage Rules và avatar path. Phạm vi shared rộng hơn một PR UI feature thông thường.
- PR #22 chia sẻ **6 file đã thay đổi** với nhánh local feat/product-readiness-ui-crud: MainActivity.kt, UniFlowTheme.kt, CareerShellScreen.kt, PerformanceNavGraph.kt, ProjectScreen.kt và RootNavGraph.kt. Không gộp hai nhánh bằng merge/cherry-pick mù; cần review diff và chọn từng thay đổi để tránh mất phần của bên kia.
- Điều kiện đề xuất trước merge: ảnh runtime/light-dark trên đúng build; Android SDK upload/read/delete/error cho avatar hoặc test SDK tương đương; review độc lập, Khoa/Tech Lead và owner bị ảnh hưởng; kiểm tra lại Storage membership/revocation.
- **Không kết luận PR #22 đã sẵn sàng merge chỉ vì CI xanh và GitHub báo clean.**

### 5.2. Nhận xét cụ thể PR #18

- Head f6d7220; phạm vi P1 gồm F5.05–07, F5.11–12, có 17 ảnh P1 và 49 files theo PR description.
- CI/build checks xanh và GitHub báo mergeable clean ở lượt lấy dữ liệu; review API trả về chưa có review entry.
- PR body nêu 58/58 unit tests, lint 0 errors/11 warnings và build success trên candidate da2cacf ngày 17/12. 17 ảnh điện thoại được ghi theo candidate/mã nguồn và patch USB riêng; không gán các ảnh cũ cho candidate build mới.
- Academic eligibility dùng fixture học vụ. Career repository vẫn InMemory/fake. Vì vậy chưa xem dữ liệu TV4 thật, Calendar consumer TV1, FileRepository TV2 và ProjectSummary TV3 là đã tích hợp.
- Branch cần cập nhật từ origin/develop hiện tại vì được đồng bộ từ mốc cũ hơn #19–#21. Sau khi cập nhật phải chạy lại checks và xác định chính xác những files/commit còn thuộc PR.
- **Khuyến nghị:** giữ PR mở đến khi review producer/consumer và cập nhật candidate; chưa merge chỉ dựa vào CI.

### 5.3. Đánh giá PR đã merge

Các merge cho thấy quy trình đã xử lý được review và CI ở nhiều nhánh: #17 có peer TV2/TV3, #16 có follow-up loại cross-owner changes và runtime tests, #19 sửa test/evidence và được TV2 approve, #20 có TV2 approve ở head fade9c9. Một số review từng có CHANGES_REQUESTED ở commit trước khi sửa; lịch sử đó giải thích vì sao có follow-up commit.

Kết quả merge chỉ xác nhận code được tích hợp vào develop. Các phần như Cloud deployment, Viewer thật, Career persistence hay Project Storage không tự hoàn tất chỉ nhờ PR liên quan đã merge.

## 6. Bằng chứng kiểm thử hiện có

### 6.1. Develop và các PR Foundation

| Mốc | Bằng chứng đã ghi | Giới hạn |
|---|---|---|
| PR #17 Storage | BoM 34.19.0 resolve Storage SDK; debug/release wiring được kiểm tra; assembleDebug, assembleDebugAndroidTest, 29/29 unit tests; HTTP Firestore 10/10 và Storage 8/8 | PR body ban đầu ghi người thực hiện chưa chạy instrumentation vì thiếu RAM. Audit/history và peer TV2 ghi Android Storage SDK 2/2 trên API 36. Đây là bằng chứng độc lập được ghi nhận; không lẫn 8/8 HTTP Rules với 2/2 SDK instrumentation. Không có Cloud result. |
| PR #19 Timetable | Tại candidate 37f6f54: 113/113 toàn repo; assembleDebug/APK Android test/lint; Firestore smoke 10/10; instrumentation Timetable 1 test; 8/8 ảnh runtime | Candidate trước các sửa Rules/session tiếp theo. |
| PR #20 Session/Rules | Tại candidate 70aab74: 183/183 unit tests; 52/52 Firestore smoke; instrumentation Timetable 2 tests; 5 ảnh A→logout→B; build/debug Android test APK/lint | Không kiểm tra Firebase Cloud. Evidence này không thay A06 consumer sign-off toàn repo. |
| PR #21 Android SDK baseline | PR checks hiện thấy build/test success | Báo cáo này không chạy lại build và không suy rộng thành device compatibility mọi máy. |
| PR #16 Project follow-up | 73 JVM tests; 58 Project Emulator checks; Functions build và 4 unit cases; 17 instrumentation (1 integration +16 regression) trên AVD; 16 PNG được review | Đây là evidence theo candidate/follow-up PR #16; cần xem limitation Cloud/region/callable trong TV3 docs. |
| PR #15 Learning | Báo cáo PR ghi build/lint và lượt rerun 61/61 unit tests; 7/7 ảnh xem ở AVD | Dữ liệu Learning là mock/cache. Không phải Firebase Storage SDK upload production flow. |
| PR #8 Career | 43/43 unit tests, build/lint; 19 ảnh P0 trên Samsung Android 11; regression Calendar opt-in | Career vẫn in-memory và LinkedEvent consumer TV1 vẫn INTEGRATION_PENDING. |
| PR #18 P1 Career | PR description ghi 58/58 unit tests, build/lint, 17 ảnh P1 từ lượt trước | Chạy lại sau khi đồng bộ develop mới; chưa có review. |
| PR #22 TV3 P1 | PR description: build, 15 Storage Rules checks, compile AndroidTest | Instrumentation chưa chạy; thiếu screenshot của PR build hiện tại, chưa có approval. |

### 6.2. Nhánh local product-readiness

build/product-readiness ở 148b52a, trước origin/develop 7 commit:

- Theme token sáng/tối, component chung và App Shell.
- Deadline Firestore CRUD, trạng thái hoàn thành, lọc; Dashboard/Calendar ngày–tuần–tháng đọc Timetable + Deadline.
- Guard không xóa document đang được tham chiếu; Career demo container theo UID; cải thiện error/loading chung.
- Đã có APK debug và APK test artifact trong output của nhánh.
- XML JUnit lưu ở build/product-readiness/android/app/build/test-results/testDebugUnitTest: **185 tests, 0 failures/errors/skipped**.
- Report của nhánh ghi assembleDebug, assembleDebugAndroidTest, testDebugUnitTest và lintDebug thành công; 52 Rules checks ở candidate trước đó.
- **DeadlineRuntimeTest không được xác minh thành công trên thiết bị:** nhiều lần instrumentation dừng trước khi test bắt đầu, Android báo ANR/process crash. MainActivity mở được khi chạy riêng; không suy ra thao tác CRUD/persistence đã pass.
- Chưa có ảnh được xác minh từ nhánh product-readiness. Chưa chứng minh Deadline CRUD qua Android UI, recreate activity, đổi UID qua màn hình hoặc Firebase Cloud.
- Nhánh sạch, đã commit 7 commit, nhưng chưa push/PR và chưa review. Không nằm trong develop.

### 6.3. Loại kiểm tra cần báo cáo riêng

- **HTTP Rules smoke** kiểm tra allow/deny qua REST/Emulator.
- **Android SDK instrumentation** kiểm tra SDK Android thật giao tiếp với Emulator.
- **Gradle build/unit tests** kiểm tra compile và logic JVM.
- **Ảnh thiết bị** chứng minh trạng thái giao diện ở một build/thiết bị cụ thể.
- **Cloud verification** cần project/config/deployment và thao tác thật được cho phép.

Không dùng một nhóm kết quả để tuyên bố nhóm khác đã đạt.


## 7. Các điểm đang vướng, mức độ và tác động

| Mức | Vướng mắc | Tác động | Cách đóng |
|---|---|---|---|
| P0 | Deadline/Dashboard/Calendar của product-readiness chưa lên PR; Deadline instrumentation ANR trước khi test bắt đầu | Không thể nói F1.01/F1.04/F1.05 hoàn chỉnh trên develop | Ổn định AVD/runner, lấy log ANR, chạy đúng test trên candidate mới; tạo diff/PR từ develop và chụp UI |
| P0 | F1.11 Reminder chưa có scheduling/permission/cancel/reschedule evidence | Một Feature ID P0 còn thiếu luồng | TV1 chốt policy và triển khai notification local; test quyền, sửa/xóa, reboot/reschedule, chống nhắc trùng |
| P0 | Calendar mới ở local chỉ tổng hợp CLASS + personal Deadline | Không có linked event đầy đủ từ Career/Project hoặc EXAM/MEETING | Chốt A06 producer/consumer, stable ID, consent/revoke/update/delete, rồi viết adapter/test liên phân hệ |
| P0 | TV2 Firebase Course/Document/File adapters chưa được nối; viewer placeholder; metadata fake | Upload UI chưa phải file lifecycle thật; consumer downstream không có file source | TV2/TV4 chốt Course/Document contract; metadata/object state machine, retry/idempotency và cleanup; chạy Android Storage SDK |
| P0 | Project Storage write vẫn bị deny; Storage member predicate không khớp soft-delete check Firestore | Không thể bật project upload an toàn; policy revoke chưa nhất quán | Giữ write đóng; TV1+TV2+TV3 chốt project state/role; positive/negative/revoked tests trên Firestore và Storage |
| P0 | TV4 Performance dùng FakePerformanceRepository; Course/Semester producer chưa được nghiệm thu làm nguồn chính thức | GPA/eligibility và các feature consumer có thể dựa fixture | TV4 chốt policy/migration/UID persistence và contract; test TV1/TV2/TV5 consumer |
| P0 | TV5 Career dùng InMemoryCareerDataSource và dev UID trên develop | Dữ liệu không có persistence/cách ly người dùng backend đầy đủ | TV5 chuyển sang adapter theo UID sau khi A06/A05; test restart, account switch, Rules |
| P1/Review | PR #18 chưa review, branch cũ hơn develop, fixture học vụ | Có thể tạo conflict/sai bằng chứng sau merge | Đồng bộ develop, re-run checks, owner/peer review |
| P1/Review | PR #22 chưa review, thiếu screenshot current build và Storage SDK runtime | Rủi ro shared UI/Rules chưa được reviewer xác nhận | Bổ sung ảnh, SDK test, peer + Tech Lead + TV2/TV3 review |
| Tích hợp | PR #22 và product-readiness cùng sửa 6 shared files; build/develop-demo có WIP khác | Hai luồng UI có thể ghi đè app shell/nav/theme/feature UI | So diff từng file, quyết định tích hợp một chuỗi commit có review; giữ các domain fixes độc lập |
| Foundation | A05/A06 chưa khép kín; Profile rules đang deny | Không thể bật một số domain persistence hoặc contract liên phân hệ | Chốt contract trước, thêm rules theo domain/test, rồi mới nối repository |
| Cloud | Các evidence chính là Emulator/demo; chưa xác nhận deployment Cloud/Functions/rules revision và billing/region cho mọi chức năng | Chưa có bảo đảm vận hành môi trường cloud thật | Xác nhận project/region/config/permissions và kế hoạch deployment/rollback trước Cloud acceptance |
| Governance | CODEOWNERS/branch protection được tài liệu ghi chưa xác nhận enforcement; handle còn pending | Review phụ thuộc thao tác thủ công | Xác nhận account mappings và policy/check names rồi cấu hình A09 qua PR riêng |

## 8. Cập nhật PR và công việc local đang có

### 8.1. Worktree build/product-readiness

- Branch: feat/product-readiness-ui-crud @ 148b52a.
- Trạng thái Git: sạch; 7 commit ahead so với origin/develop.
- Thay đổi trải từ 24 files, gồm MainActivity/theme, Deadline repository/domain/UI/nav, Academic overview/Calendar, Learning deletion guard, Career session demo và component dùng chung Project/Performance.
- Chưa có remote branch hoặc PR cùng tên trong thông tin Git đã tra.
- Cần kiểm tra lại phạm vi PR, cập nhật base và chạy evidence chỉ sau khi ANR được giải quyết.

### 8.2. Worktree build/develop-demo

- HEAD branch develop vẫn bằng 6460d7a, nhưng working tree đang có **14 file tracked sửa và 2 path mới**.
- Tác động gồm MainActivity, UniFlowTheme, Timetable, Career fixtures/DI/UI, Learning course UI, Performance UI, Project UI, RootNavGraph; thêm StudyJournalComponents và drawable-nodpi.
- Đây là thay đổi chưa commit, chưa được ghi nhận bởi test result 185/185 của worktree product-readiness hoặc CI trên GitHub. Không gán các test cũ cho source WIP này.
- Cần quyết định file nào thuộc PR #22, product-readiness hoặc feature riêng; lưu lại ranh giới và test trên candidate tương ứng trước khi push.

### 8.3. Worktree gốc

Branch hiện tại ở thư mục gốc vẫn là feature/tv1-academic @ d77bbf0. Có các đường dẫn untracked: UniFlow-full.zip, android/hs_err_pid20232.log, android/replay_pid20232.log, ui-assets/, uniflow-ui-proposal.html. Chúng đã tồn tại trước khi tạo báo cáo và được giữ nguyên.

Bản báo cáo này là file mới duy nhất được tạo trong root working tree ở lượt này. Backup branch và stash vẫn giữ SHA đã ghi tại mục 2.

## 9. Kế hoạch thực hiện tiếp theo

### Bước 1 — Làm rõ nhánh UI và PR hiện có

1. Xin review PR #22 từ peer độc lập, Khoa/Tech Lead, TV2 (document Storage) và TV3 (project/avatar scope).
2. Bổ sung ảnh từ chính build PR #22; chạy Android SDK upload/download/delete/failure trên Emulator. Giữ riêng Rules HTTP, SDK instrumentation và build.
3. Đối chiếu sáu file chung giữa PR #22 và feat/product-readiness-ui-crud; rà các sửa đổi chưa commit trong build/develop-demo.
4. Không cherry-pick toàn bộ product-readiness vào PR #22; chọn từng commit/file theo ownership và acceptance.

### Bước 2 — Cập nhật PR TV5 P1

1. Đồng bộ #18 với origin/develop@6460d7a theo workflow review.
2. Re-run unit/build/lint và cập nhật SHA trong mô tả.
3. TV4 xác nhận nguồn/policy AcademicSummary; TV1 xác nhận LinkedEvent producer/consumer; TV2/TV3 review phụ thuộc file/project nếu phạm vi thay đổi.
4. Giữ trạng thái integration pending ở những consumer chưa chạy được.

### Bước 3 — Hoàn thiện Academic P0

1. Chạy Deadline instrumentation trên AVD đã ổn định, lấy diagnostics ANR và xác minh CRUD/reopen/recreate/error/cross-UID.
2. Đưa Dashboard/Calendar/Deadline từ nhánh local thành PR có phạm vi rõ, build và evidence đúng commit.
3. Triển khai Reminder riêng với test schedule/cancel/reschedule/permission.
4. Chốt LinkedEvent và các event type trước khi kết luận Calendar liên phân hệ.

### Bước 4 — Chốt contracts và dữ liệu thật theo dependency

1. TV4/TV2 chốt Course/Semester/Document/File/AcademicSummary contract, stable IDs, timestamps, null/error/lifecycle.
2. TV2 nối metadata + Storage SDK với state/retry/cleanup; TV3 tham gia nếu object thuộc Project.
3. TV3/TV1/TV2 giải quyết membership revocation/soft-delete nhất quán giữa Firestore và Storage trước khi mở project writes.
4. TV5 thay in-memory fixture bằng dữ liệu owner-scoped phù hợp; test opt-in LinkedEvent với consumer thật.
5. TV1/Tech Lead cập nhật A05/A06 report bằng SHA, emulator logs, test và reviewer.

### Bước 5 — Nghiệm thu integrated demo và Cloud theo hai đợt

- Đợt Emulator: 2 tài khoản, seed fixture, toàn bộ năm tab, dữ liệu liên kết, loading/empty/error/offline, account switch, persistence và deny cases.
- Đợt Cloud: chỉ sau khi được xác nhận Firebase project, region, providers, Rules/Functions revision, test accounts và rollback. Ghi cụ thể từng Cloud operation.
- Chỉ công bố P0 hoàn tất khi mỗi Feature ID có acceptance evidence, consumer/producer review và đúng source SHA.

## 10. Nguồn bằng chứng nên mở cùng báo cáo

- [Danh sách PR của repository](https://github.com/MartialKingHcmus/UniFlow/pulls)
- [PR #22 — TV3 Workspace/Appearance](https://github.com/MartialKingHcmus/UniFlow/pull/22)
- [PR #18 — TV5 Career P1](https://github.com/MartialKingHcmus/UniFlow/pull/18)
- [PR #20 — A04/A05 và TV1 follow-up](https://github.com/MartialKingHcmus/UniFlow/pull/20)
- [PR #19 — Timetable/Conflict](https://github.com/MartialKingHcmus/UniFlow/pull/19)
- [PR #17 — Firebase Storage SDK Foundation](https://github.com/MartialKingHcmus/UniFlow/pull/17)
- [Báo cáo UI evidence trên snapshot develop đã fetch](build/develop-demo/docs/reports/pr-evidence/index.html)
- [Product-readiness implementation report local](build/product-readiness/docs/reports/PRODUCT_READINESS_IMPLEMENTATION_REPORT.md)
- [Product-readiness audit local](build/product-readiness/docs/reports/PRODUCT_READINESS_AUDIT.md)
- [Firebase Foundation audit local](build/firebase-foundation-review/AUDIT_REPORT.md)
- [Roadmap A04/A05/A06](build/develop-demo/docs/development/FOUNDATION_ROADMAP_A04_A05_A06.md)
- [Team ownership](build/develop-demo/docs/development/TEAM_OWNERSHIP.md)
- [Git workflow/review policy](build/develop-demo/docs/development/GIT_WORKFLOW.md)

### Cảnh báo thời điểm của một số nguồn

Product-readiness report, PR description và roadmap có mốc 17–18/12; GitHub PR state được đối chiếu ngày 21/12. Khi mâu thuẫn, dùng SHA/ref hiện tại cho trạng thái Git và giữ nguyên mốc của log test để không biến test cũ thành test mới. Roadmap A04/A05/A06 ngày 14/12 là đầu vào lịch sử; PR #20 và evidence sau đó cập nhật thực trạng A04/A05.

**Kết luận trạng thái:** UniFlow hiện có nền tảng và nhiều luồng P0 tích hợp, nhưng đồ án đang ở giai đoạn hoàn thiện tích hợp liên phân hệ và đóng các blocker dữ liệu thật/Runtime/Review. Phần cần ưu tiên trước mắt là hai PR đang mở, Deadline Android runtime, Reminder, adapter TV2/TV4, Project Storage policy và việc tách rõ local WIP khỏi candidate gửi review.

