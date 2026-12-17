# Development Environment and Firebase Deployment Policy

## 1. Môi trường

| Environment | Mục đích | Quy định |
|---|---|---|
| Local Emulator | Phát triển, seed, Rules/SDK tests | `demo-uniflow`; dữ liệu giả |
| Integration Cloud | Kiểm thử liên phân hệ trên Firebase Cloud | Chỉ dùng sau khi Tech Lead xác minh project và cấp quyền |
| Release | APK demo/phát hành | Chỉ dùng config/data environment được phê duyệt |

## 2. Local Emulator snapshot

Theo `firebase/firebase.json`:
- Auth: 9099.
- Firestore: 8080.
- Storage: 9199.
- Functions: 5001.
- Hosting: 5000.

`.firebaserc` default là `demo-uniflow`, local demo ID, không phải Cloud project.

Android debug dùng named Firebase app và AVD host `10.0.2.2` cho Auth/Firestore Emulator. Physical device không dùng `10.0.2.2` theo cùng cách.

```powershell
node firebase/tests/write-demo-google-services.mjs
firebase emulators:start --config firebase/firebase.json --only auth,firestore,storage --project demo-uniflow
```

Trong cửa sổ khác, chạy `node firebase/tests/emulator-smoke.mjs --seed` để tạo dữ liệu demo.

Rules smoke:

```powershell
firebase emulators:exec --config firebase/firebase.json --only auth,firestore,storage --project demo-uniflow "node firebase/tests/emulator-smoke.mjs && node firebase/tests/storage-smoke.mjs"
```

Chỉ dùng account/password do local Emulator seed tạo ra. Không dùng trong Cloud.

## 3. Android & Toolchain Baseline (D-111)

Chuẩn thống nhất trên toàn bộ nhóm và CI:

| Thành phần | Chuẩn bắt buộc / Khuyến nghị | Ghi chú kỹ thuật |
|---|---|---|
| `minSdk` | **24** (Android 7.0) | Phạm vi thiết bị hỗ trợ tối thiểu |
| `targetSdk` | **36** (Android 16) | Khớp thiết bị/AVD nhóm đang kiểm thử và tránh Android 17 `ACCESS_LOCAL_NETWORK` chặn traffic private IP (`10.0.2.2` thuộc `10.0.0.0/8`) tới Firebase Emulator local |
| `compileSdk` | **37** (Android SDK Platform 37) | Khớp AGP `9.4.1`, Kotlin `2.2.10`, AndroidX và CI |
| Bytecode target | **Java 11** | `sourceCompatibility` và `targetCompatibility` trong `android/app/build.gradle.kts` |
| Android Gradle & CI JDK | **JDK 25** | `Temurin 25` trên GitHub Actions; Android Studio JBR `25.x` ở máy dev |
| Firebase Emulator JDK | **JDK 21** (hoặc mới hơn tương thích) | Khuyến nghị dùng JDK 21 cho `firebase emulators:start` / `emulators:exec` |
| Functions runtime | **Node 22** | Khai báo tại `functions/package.json` (`engines: 22`); lưu ý cảnh báo dependency bắc cầu Realtime Database `Node >=24.12.0` đang theo dõi tại `P-004` |
| AVD & UI evidence chuẩn | Khuyến nghị **Android 16 (API 36)**, tối thiểu **Android 15 (API 35)** | Hai mức API có edge-to-edge mặc định; máy thật API 30–34 chỉ là evidence bổ sung và phải ghi rõ OS/API |
| Kết nối Emulator host | AVD: `10.0.2.2` · Máy thật USB: `127.0.0.1` + `adb reverse` | Nếu tương lai nâng `targetSdk >= 37`, **chỉ** khai báo `ACCESS_LOCAL_NETWORK` trong `android/app/src/debug/AndroidManifest.xml` (không đưa vào `src/main/AndroidManifest.xml`) và phải verify trên AVD Android 17 |

Không tự nâng runtime, `targetSdk` hoặc đổi package `engines` khi chưa kiểm tra Firebase Functions runtime support, dependency compatibility, quyền Android và CI.

## 4. Local dev script

A03 có `scripts/local-dev.ps1` với Check, Build, Emulators, Seed, Rules, Functions trong worktree `build/shared-development-environment/`. Workspace root snapshot không chứng minh script đã merge vào root. Chỉ dùng script trong root sau khi xác nhận file tồn tại và đã merge.

## 5. Debug và Release

- Debug phải trỏ Emulator.
- Release/Cloud-connected build dùng Firebase config riêng được phê duyệt.
- Không commit `google-services.json` riêng môi trường.
- Không phân phối release APK trước khi kiểm tra project ID, Android package, Auth provider, Firestore region, Storage bucket, Rules và quyền.
- Dùng explicit `--project` cho Cloud CLI; không deploy theo default ngầm định.

## 6. Cloud verification checklist

Tech Lead/người được ủy quyền xác minh:
- Firebase project ID.
- Android package `vn.hcmus.uniflow`.
- Auth providers.
- Firestore database/location.
- Storage bucket.
- Functions runtime/region nếu đã deploy.
- Billing/quota.
- Team IAM access.
- Deployed Firestore/Storage Rules revision.
- Deployed Functions revision.
- Data isolation/multi-device behavior.

`uniflow-dev-9100d` xuất hiện trong local config/metadata nhưng A01/A03 chưa xác minh đầy đủ. Không gọi Cloud dev là Ready trước khi có evidence.

## 7. Device testing

A03 ghi nhận instrumentation có thể gặp startup ANR khi AVD vừa cold boot; cùng APK vượt qua hai lượt sau khi AVD ổn định. Khi test fail:
- Chờ AVD boot hoàn tất và launcher phản hồi.
- Mở app một lần trước instrumentation.
- Kiểm tra runner output, không chỉ host exit code.
- Thu logcat và ActivityManager exit info.
- Ghi đúng SHA của APK/test APK.

## 8. Deployment governance

Chỉ Tech Lead/người được ủy quyền deploy Rules, indexes hoặc Functions. Deployment record ghi project/environment, commit SHA, reviewers, Emulator evidence, result và rollback approach. Không deploy Cloud chỉ để unblock một PR/demo.
