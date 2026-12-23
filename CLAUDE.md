# Calm Launcher — working notes for Claude

A fast, low-stimulus, 100 % offline Android home-screen launcher, tuned for one device:
Samsung Galaxy S24 FE (6.7", 1080×2340, 120 Hz, One UI 8/9, Android 16–17).
Two tracks: **functional apps** are frictionless and spatially stable; **distracting apps**
are invisible and gated by a calm breathing pause (one breath, ~10 s). No streaks, no guilt, no badges.

UI copy is **German**. Code, comments, commits and this file are English.

## Before every change: is it worth it?

Applies to every change to the app, including ones the user suggests, and to your own proposals.
"Never change a running system": what works stays unless the benefit is clearly larger. Check before building:

1. **Purpose:** does it serve what the app is for, or does it work against it?
2. **Risk:** what could it break (data, launcher basics, gestures, updates)?
3. **Cost:** is it worth it although the app gets more complex? Is there a simpler way, or none needed?

If something speaks against it, say so first, briefly and honestly, with a recommendation, and let the
user decide. If nothing does, carry on as described under "Way of working".

## Hard rules — never break these

- **No `INTERNET` permission**, not even transitively. The manifest strips it and
  `check<Variant>ForbiddenPermissions` fails the build if it reaches the merged manifest.
  Never weaken or bypass this check. No analytics, crash reporting, Firebase or Play Services.
- Intercepted notifications live **in RAM only** — never written to disk, DataStore or a DB.
- Screen lock **only** via the optional `AccessibilityService` + `GLOBAL_ACTION_LOCK_SCREEN`.
  **Never** `DevicePolicyManager.lockNow()` (disables the S24 FE fingerprint unlock).
- App list via `LauncherApps` + `LauncherApps.Callback` and a `<queries>` block for
  `MAIN`/`LAUNCHER`. **Never** `QUERY_ALL_PACKAGES`. No `onResume` polling.
- Screen time: if `UsageStatsManager` returns an empty result (device locked), keep the
  last valid value — never overwrite with "0 min".
- Favourites order is fixed by the user; never auto-sort by usage. Never show red badges.
- No `AppWidgetHost` in the MVP.

## 120 Hz Compose rules

1. No full-screen offscreen layers: `CompositingStrategy.Offscreen` + `BlendMode.DstIn`
   fades are forbidden. Fade list edges per item via `graphicsLayer { alpha = … }`.
2. Alphabet bar: `Modifier.systemGestureExclusion` only while the bar is idle or being
   scrubbed, off during normal list scrolling; respect a 6 dp touch slop.
3. All UI models are `@Immutable` and never hold `Drawable`/`Bitmap`. Icons load async
   into a memory cache capped at 3 MB.
4. No `material-icons-extended`. Icons are hand-written monochrome outline vector XMLs.

## Agreed product decisions (override the original briefing)

- Gestures on free home space: **down** = system notification shade, **up** = search + A–Z
  (PR 2), **left/right** = user-configurable app (default use: right = tasks, left = calendar),
  **long-press** = settings, **double-tap** = lock (PR 5, accessibility service).
- Tool pop-ups for a favourite open on **long-press on that favourite** (a horizontal swipe
  would collide with the side-swipe apps).
- The silent notification hub is reached deliberately (Quick Settings tile "Gesammelt", search or a gesture),
  never via a counter or badge. It collects only distracting apps plus apps the user adds
  ("Still sammeln"); calls, alarms, navigation, media and other ongoing notifications are never
  touched. Opening a distracting app from the hub always goes through the gate.
- Friction gate (PR 3): breathing pause of one full breath (4.5 s in, 5.5 s out, ~10 s; no countdown, the breath is the timer) with "Was steht danach an?". **"Zurück zum Alltag"
  is available immediately**; only "Trotzdem öffnen" waits. After "Trotzdem öffnen" the same
  app is not gated again for a few minutes. With the optional accessibility service enabled,
  the gate also catches launches from notifications, recents and links.
- Later candidate: optional per-app greyscale for gated apps (needs WRITE_SECURE_SETTINGS
  via ADB); otherwise point users to One UI Modes & Routines.

## Design tokens

- Backgrounds `#0E1012` (night) … `#14171A` (day); text `#E8EAED`, muted `#B4B8BE`.
  Every text/background pair must stay ≥ 7:1 (WCAG AAA) — enforced by `ContrastTest`.
- Dark-only, no dynamic colour. Rows 56–60 dp high, 24 dp horizontal edge margin.
- Layout: top ~38 % passive (clock, date, screen time), bottom ~62 % interactive.

## Architecture

Single module `:app`, package `io.github.skavos.calmlauncher`:

```
core/designsystem/   palette, theme, typography, shared composables
core/…               small shared utilities
data/<area>/         repositories over Android APIs and DataStore
feature/<area>/      UiState + ViewModel + stateless composables
```

- Manual DI (an `AppContainer` owned by the `Application`), no Hilt/Koin.
- Coroutines + `StateFlow`; persistence with DataStore Preferences only.
- Single activity: `CATEGORY_HOME`, `singleTask`, `stateNotNeeded`, `RoleManager.ROLE_HOME`,
  predictive back enabled; back on the home screen is consumed.
- Versions only in `gradle/libs.versions.toml`. Add a library only when code uses it and
  nothing in the platform/AndroidX already covers it.
- SDKs: compileSdk 37.2 (Compose needs ≥ 37.1), **targetSdk 36** (deliberate; raise only with a reviewed behaviour-change
  check), minSdk 35. Java/Kotlin bytecode target 17, built with JDK 21.

## Way of working

- **Plan first**: propose a short plan per step and wait for the user's go.
- **State first, UI second**: `@Immutable` UiState → repository/use case → ViewModel
  (`StateFlow`) → JVM unit tests → then stateless composables with `@Preview`, collected
  via `collectAsStateWithLifecycle()`.
- Keep logic in plain Kotlin where possible so it is testable on the JVM (no Robolectric
  unless unavoidable).
- Small, focused commits. Never edit anything under `build/`.

## Build & verify

The cloud sandbox has **no Android SDK** and cannot reach Google Maven — do not try to
install either. Verification happens in GitHub Actions:

- `.github/workflows/ci.yml` (pull requests + pushes to master): `./gradlew assembleDebug testDebugUnitTest lintDebug`,
  then an unsigned R8 `assembleRelease`.
  Feature-branch pushes only run CI through their PR, so open the PR right after the first push.
- `.github/workflows/release.yml` (tags `v*` or manual): signed R8 release →
  GitHub release asset `calm-launcher-vX.Y.Z.apk` (installed/updated via Obtainium).
  Needs secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

After pushing, check the result with
`gh api "repos/Skavos/calm-launcher/commits/<sha>/check-runs"`. For a failure, read the
full job log (the check-run id is the job id) and grep for `What went wrong`:
`gh api repos/Skavos/calm-launcher/actions/jobs/<id>/logs > <scratchpad>/ci.log`.
Pure-Kotlin logic (no `android.*`/`androidx.*` imports except `@Immutable`) can also be
compiled and tested locally with a downloaded `kotlinc` + JUnit jars from Maven Central;
ViewModels also run there with two tiny stubs (`androidx.lifecycle.ViewModel` with a
`viewModelScope` on `Dispatchers.Main.immediate`); Compose and Android code are only verified in CI.

Only report a step as done once CI is green.

Signing: debug builds use the committed, non-secret `app/debug.keystore` (stable updates
of the `.dev` app). The release key lives only in GitHub secrets — never commit it.
