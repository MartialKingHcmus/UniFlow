# PR #16 — review follow-up, 2026-12-17

Review: [tlvhoang06 / Changes Required](https://github.com/MartialKingHcmus/UniFlow/pull/16#pullrequestreview-6368152064).

| Request | Resolution |
|---|---|
| Remove cross-owner changes | Academic/Learning/Performance/Career match develop exactly. Redundant localization strings and UiText adapter removed. |
| Update integration base | Merged develop `e3d851e`, preserving the history used by local `tv3-p1`. No force-push or changes to develop/main. |
| Actual UI evidence | 16 original AVD PNGs in `images/tv3/review-2026-12-17/`; six scenario articles in the TV3 report. |
| Runtime verification | Real MainActivity and Auth/Firestore/Functions SDK flow, plus Auth/Project/Settings regression passed. |

## Source and runtime fixes

Source `70f71d5` includes Settings fix `83ebf7c` and callable demo fix `ce03b87`.
JDK 25 / Node 22; Android 15/API 35 AVD, KVM, 540×1080; Firebase Emulator
`demo-uniflow` through ADB reverse. Fixture data is created through authenticated
Android callables, without substituting fake screen repositories. Screenshot
accounts use `example.test`, with no personal credentials.

Firebase Functions 22.1.1's legacy IID dependency rejected the old demo key shape
before calling the Emulator. Named app configuration and the clean-build fixture
now use a syntactically valid, deliberately fake 39-character key. It is not a
usable Cloud credential.

Light-to-Dark switching exposed repeated Activity recreation. An Application-lived
StateFlow now retains preferences across recreation. Native night mode runs in a
keyed LaunchedEffect instead of the composition side-effect block. The final
tests verify Light/Dark pixels, persistent preferences and unsent Project drafts
surviving locale recreation.

## Verification

```sh
cd android
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug \
  :app:assembleDebugAndroidTest -PfirebaseEnvironment=emulator \
  -PfirebaseEmulatorHost=127.0.0.1
```

- Build/lint passed; **73 JVM tests**, zero failures/errors/skips.
- Functions build and **4 individual unit cases** passed.
- Local Emulator: **10 Rules checks + 58 Project checks** passed.
- **1 full runtime instrumentation test** passed: project/task creation, all five
  Kanban states, milestone, task editor, VI/EN, Light/Dark, ISO/12h, Activity
  recreation, confirmed sign-out, account B isolation and account A return.
- **16 regression instrumentation tests** passed: 4 Auth, 1 account, 9 Project
  forms and 2 MainActivity Settings. No failures or skips; **17 total passed**.
- All 16 original PNGs were visually reviewed. Site link/asset check and diff
  whitespace/conflict checks passed.

The current Emulator APK was installed and opened successfully on Nam's Realme
RMX5062 at his request. Automation and screenshots run only on the separate AVD.
The phone uses local data over USB; `a@abc.cc` and the seed-script password are
available. Keep the cable and local services running while testing.

## Review boundaries

This follows the reviewer's option to remove cross-owner package changes.
Shared Auth/session, Firebase environment, AppCompat locale, navigation/theme,
Settings and dependencies still require Khoa and affected-owner review.
Other modules keep their owners' presentation/language; the checks here do not
certify their domain features. Cloud deployment/billing/OAuth changes and new
Cloud runtime verification are outside this follow-up. Changes Requested stays
under the reviewer's control until they review again.

[Runtime screenshots and steps](../reports/pr-evidence/index.html#tv3-pr16-review).
