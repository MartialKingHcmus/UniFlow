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

## 3. Toolchain snapshot

A03 ghi nhận:
- Android Gradle: JDK 25.
- Android SDK Platform 37.
- Emulator terminal: JDK 21 hoặc mới hơn.
- Functions package khai báo Node 22.
- A03 test Functions trên Node 22.24.0 đạt 2/2.
- Dependency Realtime Database bắc cầu cảnh báo yêu cầu Node >=24.12.0; A01 từng test Functions trên Node 24.

Không tự nâng runtime hoặc đổi package engines khi chưa kiểm tra Firebase Functions runtime support, dependency compatibility và CI.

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
