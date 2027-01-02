# Start here — UniFlow v3.1

1. Open the [Documentation Index](../README.md) and read the root [business baseline](../../UniFlow_Project_Scope_and_Development_Guide_v3.1.md), [Android ADR](../architecture/ADR-001-android-ui.md) and [ownership matrix](TEAM_OWNERSHIP.md). The five feature packages share one Android app module.
2. Branch from current `develop` and select a [Ready](DEFINITION_OF_READY.md) slice. Use your feature's package and public route. Check the [Governance Index](../governance/README.md), [contract matrix](CONTRACT_MATRIX.md), [schema](../schema/README.md), [API](../api/README.md) and [open decisions](../architecture/DECISIONS.md) for dependencies.
3. For independent Android work, generate the demo debug fixture and start the local Emulator when needed using the [Firebase handoff](FIREBASE_TEAM_HANDOFF.md). Use the documented JDK and SDK. Run `./gradlew.bat assembleDebug testDebugUnitTest` in `android/` on Windows.
4. Use fakes or fixtures where a producer is pending. See the [Environment Policy](ENVIRONMENT_POLICY.md) for Local, Cloud and Release evidence. Switch to the real integration only when the contract, Rules and appropriate tests are ready. Keep fixtures isolated from real data.
5. Collect evidence and request review using the [Definition of Done](DEFINITION_OF_DONE.md), [Git workflow](GIT_WORKFLOW.md) and [PR evidence guide](PR_UI_EVIDENCE.md).

| Member guide | Package / root route | Independent starting point |
|---|---|---|
| [TV1 Khoa](tv1-academic.md) | `feature.academic` / `academic` | Academic logic with seeded or fake Course/Semester |
| [TV2 An](tv2-learning.md) | `feature.learning` / `learning` | My Courses and library with fake Course/File providers |
| [TV3 Nam](tv3-project.md) | `feature.project` / `project` | Project UI and permission-aware task flows with local fixtures |
| [TV4 Hoàng](tv4-performance.md) | `feature.performance` / `performance` | GPA and planning logic with deterministic Course/Attempt fixtures |
| [TV5 Đạt](tv5-career.md) | `feature.career` / `career` | Career, applications and opportunity flows with seed data and fake summaries |

The [handbook](../../index.html) retains the 74 Feature IDs and 25 business screens. Readiness gates progress from R0 ownership/architecture/navigation to R1 contracts, R2 local build/Emulator, R3 integration/CI and R4 authorized Cloud/multi-device verification. They track evidence without changing the baseline milestones.
