# Shared appearance and motion

Nam requested the reference appearance across the other pages on 18/12/2026.
This extends the earlier Project-only refresh on local branch `tv3-p1`.

Settings → Visual style selects **Frosted** or **Classic**, independently of
System/Light/Dark. Frosted is the default when there is no stored style; Classic
uses the standard blue palette. Both choices and Reduce motion are local
DataStore preferences, not user-profile/schema changes. Changing visual style
does not call AppCompat's night-mode API or recreate the Activity.

Frosted shares one palette, gradient backdrop, rounded surfaces, title treatment
and dark navigation dock across Project, Academic, Learning, GPA and Career.
Settings and sign-in inherit the shared palette/backdrop too. GPA/Career use
compact horizontal pills for secondary navigation; Career removes its second
bottom navigation bar in Frosted. Their
repositories, data sources, business rules and routes are unchanged.

Academic and the course document destination are placeholders on this branch;
their refreshed presentation explicitly says the integration is pending. Other
features keep their existing mock/demo banners. Styling is not evidence that
their Cloud integrations are complete. This branch has not merged the newer
develop commits as part of the appearance change.

## Components and motion

- `UniFlowTheme`: shared palette, typography and shapes.
- `AppBackdrop`: stationary sage/olive/peach gradient in Light; near-black
  burgundy/plum in Dark with restrained rose and violet light washes. Rounded
  content panel meets a matching dock. No animated background or runtime bitmap
  blur.
- `AppTopBar`, `AppPillTabs`: shared title scale and compact secondary
  navigation. The root shell provides a user-initial avatar that opens the
  grouped Profile/settings screen; the Project search action sits on its own
  row below the page title.
- `AppCard`: flat translucent cards with a thin border in Frosted; Dark Frosted
  cards use a subtle rose/plum gradient, while Classic keeps its existing
  elevated treatment. Dark Frosted inputs use coordinated plum surfaces and
  rose focus colors. Career actions wrap instead of squeezing long labels.
- Learning uses a 144 dp adaptive grid minimum in Frosted (two columns on the
  tested 360 dp viewport), and the existing 164 dp minimum in Classic.
- Root transitions: 220 ms entry with a small horizontal offset, 140 ms exit.
- Dock pill width/color: 180 ms. Tool/subpage reveal: 180 ms, small movement and
  opacity adjustment; no removal of form state during the reveal.
- Interactive Project/course cards: 100 ms press feedback, scale 0.985.
- Project completion fill: 420 ms, using the real task fraction. The percentage
  and accessibility value remain the actual value while the bar animates.

**Reduce motion** sets these custom transition durations to zero, disables card
scaling and makes the Learning loading shimmer static. Compose animation APIs
also use the platform animation duration scale. Existing loading indicators
continue to communicate loading state. There are no looping decorative effects.

Project saveable drafts remain scoped by user/project/tool. Career retains
saveable page state when switching its sections. Navigation still uses the
existing saved back-stack entries and selection semantics.

## Review and verification

The request explicitly includes other pages. Changes in Academic/Learning/GPA/
Career are presentation only and need their owners' review alongside Khoa's
review of shared Settings, MainActivity, navigation and design-system changes.
No Cloud deployment, billing, upload-provider change or backend modification.

Use the existing Emulator workflow and build app/test APKs with
`-PfirebaseEnvironment=emulator -PfirebaseEmulatorHost=127.0.0.1`.
On memory-constrained development machines, finish Gradle with
`--max-workers=1` before starting the Android emulator.

`AppearanceFlowTest` exercises all five root tabs, a single working Settings
action per screen, style switching without Activity recreation, persistence
after recreation, Dark/Reduce motion navigation and system-bar edge continuity.
MainActivity reapplies edge-to-edge after AppCompat's resume/recreation work.
The Project style flow
checks real local callable fixtures, draft retention, calendar navigation and
search. Theme/locale automation is restricted to an isolated AVD.

References: [Compose animation guide](https://developer.android.com/develop/ui/compose/animation/quick-guide),
[animation composables and modifiers](https://developer.android.com/develop/ui/compose/animation/composables-modifiers).
