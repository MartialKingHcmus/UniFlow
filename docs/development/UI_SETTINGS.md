# Compact UI and preferences

Nam approved this first settings group in the conversation: Vietnamese/English,
system/light/dark appearance, date and 12/24-hour formats, compact/standard density,
and basic account viewing/sign-out. Display name, avatar and notifications require
separate product and shared-contract work.

## Design decisions

Use a small app bar with a persistent Settings action, a single bottom app
navigation, and flat project rows. Project headings and empty states are shorter;
counts and actions sit near their content. Task cards and forms use tighter
spacing and 8dp action corners. Other feature packages retain their owners'
presentation from develop; shared navigation labels and the Project hierarchy
continue to use scaled sp units.

Compact is the default. Standard increases content spacing. Neither mode replaces
the system font scale. Interactive controls retain at least 48dp touch targets;
compactness comes from content padding, shorter empty states and removing repeated
headers/metrics. A separate smaller font-size setting was not included because
system text-size and accessibility preferences already cover it.

References consulted:

- [Android Settings patterns](https://developer.android.com/design/ui/mobile/guides/patterns/settings): grouped preferences, clear defaults and access while signed out.
- [Material typography](https://m3.material.io/styles/typography/overview/): a small, consistent type hierarchy.
- [Android touch targets](https://developer.android.com/develop/ui/compose/accessibility/api-defaults): minimum 48dp interaction areas.
- [Linear UI refresh](https://linear.app/changelog/2026-03-12-ui-refresh): consistent headers/navigation and information that is easy to scan. This informed hierarchy, not a copied screen.

## Behavior and integration

Preferences are local, app-level DataStore values. Theme follows the system by
default; an explicit light/dark choice also updates native AppCompat night mode
and system-bar contrast. A preference write failure shows an error rather than
claiming the preference was saved. Unknown enum values fall back to supported
defaults.

Language uses Android's per-app language APIs through AppCompat, including system
Settings integration on Android 13+. Vietnamese is the base resource language;
English resources cover shared navigation, Auth, Settings and Project forms/errors.
Localization inside Academic, Learning, Performance and Career is owned by those
features and is excluded from this PR. Existing model names, course names and
user-entered content remain data. Project validation uses resource references
that resolve after locale recreation.

Date display supports system format, day-first, month-first and ISO; time display
supports system, 12-hour and 24-hour. Preview uses a fixed example timestamp in
the device timezone. These are display choices. Project editor serialization,
server timestamps, task statuses and callable payloads keep their existing
contracts. Date pickers store a local day/time as a timestamp; changing a display
format does not modify stored dates. Other feature formatting remains unchanged
from develop.

Settings remains accessible before sign-in. Account details are behind a separate
row; signing out requires confirmation. Preferences are kept when signing out.
The Cloud/Emulator selection remains a build setting and is not exposed as a
user-facing toggle.

Shared integration review should cover the AppCompat activity/locale metadata,
root theme/navigation and the DataStore dependency. There is no diff against
develop inside another owner's feature package.

## Verification

The checks include the existing Project/Auth/grade unit suites and new cases for
explicit date styles, midnight/noon, system 12/24-hour behavior, timezone day
boundaries and invalid preference values. Device tests cover DataStore persistence,
Activity recreation, language changes with an unsent Project draft and sign-out
confirmation with a fake account. No test submits a Project form to Cloud.

Run from `android/` with the existing JDK/SDK setup:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug \
  :app:assembleDebugAndroidTest -PfirebaseEnvironment=cloud
```

Use `scripts/project-dev.sh cloud-phone` for a deliberate Cloud phone build.
The UI screenshot and observed device results are recorded in the TV3 section of
[PR evidence](../reports/pr-evidence/index.html), using the exact tested source SHA.

## Verification record — 2026-12-14

Source: `274f020363e9657a880852372594a53a18b9aad5` (settings foundation in
`df49bd1`). Cloud debug app/test APKs build, lint passes, and all 35 JVM tests pass
with zero failures/errors/skips. A separate emulator debug build also passes;
the output was subsequently restored to Cloud mode.

The Cloud update was installed with `adb install -r` on Realme RMX5062 / Android
16. The compact Project list and settings were opened. A manual Light selection
visibly changed the settings surface and persisted its selected value. An initial
integration check based on the Activity's native uiMode did not describe the
actual Compose surface; the final test checks rendered pixels for Light and Dark,
and the stored preference separately. Manual review also identified light status
icons over the light settings background; dialog windows now explicitly apply the
chosen theme's system-bar appearance.

The 9 Project form, 4 isolated Auth and 1 fake-account confirmation tests passed on
the updated app. Two MainActivity settings tests remain **not verified on the
final harness**: the phone locked during the subsequent run, preventing the app
from staying in the foreground. The harness now keeps the test Activity's screen
on across recreation and removes that flag in cleanup; it changes no system
screen-timeout setting. Device unlock is needed to rerun those two cases and
capture final screenshots. Earlier builds of the locale draft test passed, but
that does not replace the pending run of the final test harness.

The native screenshots viewed during development were not added as final PR
images because the last dialog-bar change still needs an unlocked-device visual
check. See the latest TV3 evidence entry for this limitation. These checks do not
deploy or prove the Project callable backend on Cloud.


After the develop merge at `ab6cd0c`, a new device settings attempt timed out at
the initial UI and was then stopped at Nam's request because automated screen
changes were disruptive. No device automation should be restarted without a new
request. The 52 merged-source JVM tests, Cloud build and lint passed; those checks
do not close the pending settings/device acceptance.


## PR #16 follow-up — 2026-12-17

The old timeout/interruption records above are historical. Source `70f71d5`
passed both MainActivity Settings tests on an isolated Android 15/API 35 AVD,
including Light/Dark pixels, stored formats, locale recreation and an unsent
Project draft. A full real-SDK Project/Settings/account flow also passed, with
16 original screenshots. Preferences now keep an Application-lived snapshot
through recreation, and native night mode runs in a keyed LaunchedEffect.
The phone received the verified APK at Nam's request; automation ran on the AVD.
See [review fixes](PR16_REVIEW_FIXES.md) and
[runtime evidence](../reports/pr-evidence/index.html#tv3-pr16-settings).
