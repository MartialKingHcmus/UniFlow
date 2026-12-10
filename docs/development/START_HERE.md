# Start here — UniFlow v3.1

1. Read [canonical baseline](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md), [open decisions](../architecture/DECISIONS.md), [schema](../schema/README.md) and [API](../api/README.md).
2. Check your [owner page](TEAM_OWNERSHIP.md) and [contract matrix](CONTRACT_MATRIX.md). The five feature packages are inside one Android `app` Gradle module.
3. Open `android/` in Android Studio and run `.\gradlew.bat assembleDebug`, `.\gradlew.bat testDebugUnitTest`. Never claim a placeholder screen is done.
4. For Firebase local, follow [Shared Firebase foundation](FIREBASE_FOUNDATION.md). Debug uses `demo-uniflow` Auth/Firestore emulators; release uses the approved cloud config.
5. After team approval, create `develop` from the latest agreed `main`, merge the shared Firebase Foundation through a PR, then create your feature branch from the updated `develop`; see [Git workflow](GIT_WORKFLOW.md).
6. Start P0 using `core/model` contracts and Fake repositories. Replace fake only after schema/rules and emulator tests pass. Read [Ready](DEFINITION_OF_READY.md) and [Done](DEFINITION_OF_DONE.md).

Per-member entry points: [Khoa](tv1-academic.md), [An](tv2-learning.md), [Nam](tv3-project.md), [Hoàng](tv4-performance.md), [Đạt](tv5-career.md). Full 74 feature details and five screens each remain in the [website](../../index.html).

Readiness gates in original M0–M6 sequence: R0 baseline/owners/navigation; R1 contracts/fakes; R2 build/emulator/rules; R3 integration tests/PR workflow. Gates do not change the ten-week baseline or its checkpoint.
