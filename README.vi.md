<p align="center">
  <img src="android/app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" alt="Biểu tượng ứng dụng UniFlow" width="96" height="96">
</p>

<h1 align="center">UniFlow</h1>

<p align="center">
  <strong>Không gian học tập trên Android dành cho sinh viên.</strong><br>
  Lên lịch học, sắp xếp tài liệu, phối hợp làm dự án nhóm và theo dõi mục tiêu học tập, nghề nghiệp.
</p>

<p align="center">
  <a href="README.md">English</a> · Tiếng Việt
  &nbsp;·&nbsp; <a href="docs/development/START_HERE.md">Hướng dẫn phát triển</a>
  &nbsp;·&nbsp; <a href="docs/README.md">Tài liệu</a>
</p>

<p align="center">
  <a href="https://github.com/MartialKingHcmus/UniFlow/actions/workflows/android-build.yml"><img src="https://github.com/MartialKingHcmus/UniFlow/actions/workflows/android-build.yml/badge.svg?branch=develop" alt="Trạng thái build Android trên develop"></a>
  <a href="https://github.com/MartialKingHcmus/UniFlow/actions/workflows/functions-ci.yml"><img src="https://github.com/MartialKingHcmus/UniFlow/actions/workflows/functions-ci.yml/badge.svg?branch=develop" alt="Trạng thái Functions CI trên develop"></a>
</p>

<p align="center">
  <a href="android/"><img src="https://img.shields.io/badge/Android-1B5E42?style=flat-square&amp;logo=android&amp;logoColor=white" alt="Android"></a>
  <a href="android/"><img src="https://img.shields.io/badge/Kotlin-6946B8?style=flat-square&amp;logo=kotlin&amp;logoColor=white" alt="Kotlin"></a>
  <a href="docs/architecture/ADR-001-android-ui.md"><img src="https://img.shields.io/badge/Jetpack%20Compose-285997?style=flat-square&amp;logo=jetpackcompose&amp;logoColor=white" alt="Jetpack Compose và Material 3"></a>
  <a href="docs/development/FIREBASE_FOUNDATION.md"><img src="https://img.shields.io/badge/Firebase-9E3C28?style=flat-square&amp;logo=firebase&amp;logoColor=white" alt="Firebase"></a>
  <a href="functions/"><img src="https://img.shields.io/badge/TypeScript-245B91?style=flat-square&amp;logo=typescript&amp;logoColor=white" alt="TypeScript"></a>
  <a href="functions/package.json"><img src="https://img.shields.io/badge/Node.js%2022-315E33?style=flat-square&amp;logo=nodedotjs&amp;logoColor=white" alt="Node.js 22"></a>
  <a href="docs/development/TV3_SUPABASE.md"><img src="https://img.shields.io/badge/Supabase%20Sandbox-245B48?style=flat-square&amp;logo=supabase&amp;logoColor=white" alt="Supabase sandbox cho Project"></a>
  <a href="supabase/"><img src="https://img.shields.io/badge/Deno-2E3746?style=flat-square&amp;logo=deno&amp;logoColor=white" alt="Deno"></a>
  <a href="docs/development/TV3_P1.md"><img src="https://img.shields.io/badge/Gemini-4554A5?style=flat-square&amp;logo=googlegemini&amp;logoColor=white" alt="Gemini AI"></a>
</p>

<p align="center">CSC13009 Phát triển ứng dụng di động · Nhóm 08, TabToCode</p>

<p align="center">
  <a href="#sản-phẩm">Sản phẩm</a> · <a href="#kiến-trúc">Kiến trúc</a> ·
  <a href="#bắt-đầu">Bắt đầu</a> · <a href="#cấu-trúc-repository">Cấu trúc repository</a>
</p>

---

## Sản phẩm

| Phân hệ | Phạm vi |
| --- | --- |
| **Lịch học** | Thời khóa biểu, sự kiện học tập và hạn nộp. |
| **Học tập** | Môn học, tài liệu và các thao tác với tệp. |
| **Dự án** | Vai trò thành viên, bảng công việc, cột mốc, lịch họp và tài nguyên nhóm. |
| **Kết quả học tập** | Điểm, mục tiêu GPA, khung chương trình và tiến độ tốt nghiệp. |
| **Nghề nghiệp** | Cơ hội, hồ sơ ứng tuyển, mục tiêu nghề nghiệp và kế hoạch portfolio. |

[Tài liệu phạm vi v3.1](UniFlow_Project_Scope_and_Development_Guide_v3.1.md) mô tả nghiệp vụ của sản phẩm. Xem [hướng dẫn phát triển](docs/development/README.md) và [báo cáo kiểm thử](docs/reports/README.md) để biết tiến độ và bằng chứng theo từng phân hệ.

<!-- Thêm thư viện ảnh giao diện đã duyệt tại đây khi có ảnh chụp mới. -->

## Kiến trúc

```mermaid
flowchart LR
    App["Ứng dụng Android<br/>Kotlin · Compose · Material 3"]
    Auth["Firebase Authentication"]
    Data[("Firestore")]
    Functions["Firebase Cloud Functions<br/>TypeScript · Node.js 22"]
    Edge["Supabase Edge Function<br/>Sandbox tùy chọn cho Dự án"]
    Storage[("Kho tệp riêng tư của dự án")]
    Gemini["Gemini<br/>Tạo bản nháp bằng AI"]

    App --> Auth
    App --> Data
    App --> Functions
    App -. sandbox Dự án .-> Edge
    Functions --> Data
    Edge -->|xác thực Firebase ID token| Auth
    Edge --> Data
    Edge --> Storage
    Functions -. tùy chọn .-> Gemini
    Edge -. tùy chọn .-> Gemini
```

Một mô-đun Android chứa năm phân hệ dùng chung điều hướng, thành phần giao diện và hợp đồng repository. Firebase cung cấp xác thực và truy cập dữ liệu. Cấu hình Supabase tùy chọn xử lý lệnh và tệp riêng tư của Dự án trong [sandbox TV3](docs/development/TV3_SUPABASE.md). Xem [quyết định kiến trúc Android](docs/architecture/ADR-001-android-ui.md) để biết cách tổ chức mô-đun và vòng đời màn hình.

## Bắt đầu

**Yêu cầu** · Android Studio, JDK 25, Android SDK Platform 37 và Node.js 22.

```sh
git clone https://github.com/MartialKingHcmus/UniFlow.git
cd UniFlow
node firebase/tests/write-demo-google-services.mjs
cd android
bash ./gradlew assembleDebug testDebugUnitTest -PfirebaseEnvironment=emulator -PprojectBackend=firebase
```

Trên Windows, chạy `.\gradlew.bat assembleDebug testDebugUnitTest -PfirebaseEnvironment=emulator -PprojectBackend=firebase` từ thư mục `android/`. Cấu hình mẫu sử dụng môi trường local `demo-uniflow`.

<details>
<summary><strong>Chạy demo Dự án local trên điện thoại qua USB</strong></summary>

Giữ terminal thứ nhất chạy. Lệnh ở terminal thứ hai tạo nhóm mẫu và cài **UniFlow Local** như một ứng dụng riêng trên điện thoại đã kết nối.

```sh
# Terminal 1 · từ thư mục gốc của repo
bash scripts/project-dev.sh services

# Terminal 2 · từ thư mục gốc của repo
bash scripts/project-dev.sh mock-phone
```

Xem [kịch bản nhóm local](docs/development/TV3_P1.md#local-team-scenarios) để biết các vai trò dùng thử và [hướng dẫn bàn giao Firebase](docs/development/FIREBASE_TEAM_HANDOFF.md) để cấu hình Emulator.

</details>

<details>
<summary><strong>Kiểm thử backend hoặc mở cẩm nang dự án</strong></summary>

Từ thư mục gốc của repo, cài thư viện cho Functions, build mã TypeScript và chạy kiểm thử.

```sh
npm ci --prefix functions
npm run build --prefix functions
npm test --prefix functions
```

Để xem cẩm nang tĩnh, chạy `python -m http.server 8000` rồi mở [localhost:8000](http://localhost:8000). Dùng `python scripts/verify_site.py` để kiểm tra liên kết và ID trong trang.

</details>

## Cấu trúc repository

| Đường dẫn | Nội dung |
| --- | --- |
| [`android/`](android/) | Ứng dụng Android, giao diện dùng chung, các phân hệ và bộ kiểm thử. |
| [`firebase/`](firebase/) · [`functions/`](functions/) | Firebase Rules, index, cấu hình thử nghiệm Emulator và callable TypeScript. |
| [`supabase/`](supabase/) | Edge Function tùy chọn cho Dự án và migration cấu hình kho tệp riêng tư. |
| [`web-upload/`](web-upload/) | Giao diện web hỗ trợ tải tệp lên. |
| [`docs/`](docs/) · [`index.html`](index.html) | Quyết định kiến trúc, hợp đồng dữ liệu, hướng dẫn phát triển và cẩm nang tĩnh. |

## Nhóm phát triển và đóng góp

**TabToCode · Nhóm 08** — Võ Minh Khoa (Tech Lead và Lịch học), Huỳnh Vĩnh An (Học tập), Nguyễn Quốc Nam (Dự án), Trương Lê Vũ Hoàng (Kết quả học tập) và Trần Tiến Đạt (Nghề nghiệp).

Tạo nhánh từ `develop` và mở pull request về `develop`. Xem [hướng dẫn đóng góp](CONTRIBUTING.md), [quy trình Git](docs/development/GIT_WORKFLOW.md) và [bảng phân công](docs/development/TEAM_OWNERSHIP.md). [Báo cáo đối chiếu repository](docs/reports/REPOSITORY_CONSISTENCY_AUDIT.md) ghi lại kết quả kiểm tra theo nhánh và commit.
