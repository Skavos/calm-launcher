# AGENTS.md – Calm Launcher

A fast, low-stimulus, 100 % offline Android home screen for **one** user and one device: Samsung Galaxy S24 FE (6.7", 1080×2340, 120 Hz, One UI 8/9, Android 16–17). UI copy and user docs are **German**; code, comments, commits and this file are English.

## Core idea
**Useful apps open without friction, distracting ones need one calm breath.** Functional apps are fast and always in the same place. Distracting apps are invisible and open only after a breathing pause. No streaks, no guilt, no badges. The user is very happy with Calm as it is: leave it alone unless they ask, except for obvious bugs.

## Working together (same in all of the user's apps)
- **Before every change: is it worth it?** Also for changes the user suggests and for your own proposals. "Never change a running system": what works stays unless the benefit is clearly larger.
  1. **Purpose:** does it serve what the app is for, or work against it?
  2. **Risk:** what could it break (data, launcher basics, gestures, updates)?
  3. **Cost:** is it worth it although the app gets more complex? Is there a simpler way, or none needed?

  If something speaks against it, say so first, briefly and honestly, with a recommendation, and let the user decide.
- **Plan first:** for anything beyond an obvious bug, propose a short plan and wait for the user's go.
- **Own judgement:** do not agree at once. When the user objects, check again and give reasons, even if the result is "stays as it is". "Entscheide du" means: decide and give a brief reason.
- **An app is finished** when the user likes opening it, finds everything at once, trusts it and no longer thinks about it. Say so then, and do not propose the next rebuild on your own.
- **Evidence over feeling:** studies and measurements decide, with source and honest limits. Look into `docs/ENTSCHEIDUNGEN.md` first and do not propose rejected ideas again.
- **Never remove anything unasked:** features and habits go only after asking. If the topic is logic or handling, the look stays.
- **Dictated messages:** names and technical terms often arrive garbled. Read for the meaning, state your reading briefly, ask only when it is truly unclear.
- **Answers to the user:** German, short, simple words. Always say what is checked and what is not (usually the real phone).
- **Visible changes** are shown as an image first when they are more than a detail. For taste or logic: a few drafts with a recommendation and a few questions to tap.
- **Git:** several chats often work at the same time. `git fetch` and merge `origin/master` before starting and before every push; never overwrite, never force-push. Merging to `master` and publishing a release only when the user allowed it in this chat.
- **Public repo:** no real data, names, addresses, keys, and no personal things from chats, including which banks, shops or services the user has on their phone.
- **Keep docs in step:** when a rule changes, replace the old sentence here instead of adding a second one. Reasons and rejected ideas go to `docs/ENTSCHEIDUNGEN.md`. This file stays under 200 lines.

## Look and wording (same in all of the user's apps)
- **No AI look, the most important wish:** no filler phrases, no texts that explain the interface, no gradients, shadows, boxes around everything or coloured bars.
- **Same things look and read the same, different things differ.** Every function has exactly one place and one name.
- **SEEV** (salience, effort, expectancy, value): frequent and important things are easy to see and near the thumb, rare ones further away, everything where one expects it. **CRAP** (contrast, repetition, alignment, proximity) for the arrangement.
- **Not crowded:** one main action per page, nothing said twice. Never hide something the user has set up.
- **Nothing changes silently:** a button does only what it says, anything else is stated. "Rückgängig" instead of a confirmation. Nothing appears or disappears without showing why.
- **No administration:** the app suggests, the user picks. Few terms, no question the app can answer itself, no pressure from things that cannot be done right now.
- **Reward, never punish:** no streaks, no blame, nothing red. Claim nothing that is not true.
- **German copy:** short everyday words, the terms One UI uses, what something *does* rather than what it is called internally. No "→", "…", "·", "✓" and no dashes in the UI.

## Hard rules – never break these
- **No `INTERNET` permission**, not even transitively. The manifest strips it and `check<Variant>ForbiddenPermissions` fails the build if it reaches the merged manifest. Never weaken or bypass this check. No analytics, crash reporting, Firebase or Play Services. The usage journal the user asked for is a local file and stays one: app names and times only, no typed text, no content of appointments or notifications, eight weeks, never shown as numbers in Calm.
- Intercepted notifications live **in RAM only**, never on disk, in DataStore or a DB.
- Screen lock **only** via the optional `AccessibilityService` + `GLOBAL_ACTION_LOCK_SCREEN`. **Never** `DevicePolicyManager.lockNow()` (disables fingerprint unlock).
- App list via `LauncherApps` + `LauncherApps.Callback` and a `<queries>` block for `MAIN`/`LAUNCHER`. **Never** `QUERY_ALL_PACKAGES`. No `onResume` polling.
- Screen time: if `UsageStatsManager` returns an empty result (device locked), keep the last valid value, never overwrite it with "0 Min.".
- The order of favourites is fixed by the user; never sort by usage. Never show badges or counters.
- The accessibility catch-all applies to distracting apps only. It sees alarms and incoming calls and must never stand in front of them.
- No widgets (`AppWidgetHost`).

## Agreed product behaviour
- **Gestures on free home space:** down = system notification shade, up = search + A–Z, left/right = an app the user picks, long-press = settings, double-tap = lock. Fixed except for left/right.
- **Favourites:** at most 6 (4–5 recommended). Long-press opens the related apps and the menu **above** the pressed row, the entry used most right above the thumb. No horizontal swipe there, it would collide with the side swipes.
- **What is next** (`data/moments`, `data/calendar`): at most **one** line above the favourites, only at its time: "Letzte Nacht eintragen", "Tag abschließen", "Licht aus ab HH:mm". Gone for the day after the tap, or once its app was opened some other way. No sound, no notification, no fourth line without evidence from the journal. The next appointment of today stands under the date and is not tappable. The rule for "Tag abschließen" is Klarheit's own, keep both in step.
- **Sleep times:** one pair for Nachtruhe and the lines, plus free days taken over from Siebenschläfer (`calm://zeiten`, always confirmed). Code that knows only one pair gets it through `LauncherSettings.forNight`.
- **Three steps:** visible (list), hidden (search from the first letter, no pause), distracting (search from three letters, then the pause). The three letters are intended.
- **Pause:** one full breath (0.6 s to arrive, 4.5 s in, 5.5 s out). The breath is the timer, there is no countdown. **"Zurück zum Alltag" is available at once**, only "Trotzdem öffnen" waits. The same app is not paused again for five minutes. With the accessibility service the pause also catches launches from notifications, recents and links. No longer texts in the pause.
- **Collected notifications:** reached on purpose (tile "Gesammelt", search or a side swipe), without a counter. Only distracting apps plus apps the user adds. Calls, alarms, navigation, media and other ongoing notifications are never touched. Opening a distracting app from there goes through the pause.
- **Nachtruhe:** from bedtime until half an hour after waking every app opened from Calm gets the pause, except "Nachts erlaubt", phone and settings. "Trotzdem öffnen" stays possible: no ban, no punishment.
- **Fokus:** distracting apps stay closed until the time is over; starts from the tile, the settings or the evening and morning offer on the home screen. Optionally starts a group in Curbox (on-device API, no internet). Ending early only in the settings.
- **Web apps** (Klarheit, Kilo and the others) are pinned shortcuts and judged on their own, independent of the browser. Opening one grants a 15-second pass for exactly that window.
- **Status bar** hidden on the home screen by default, can be switched on.
- **One tool per job:** Calm pauses whole apps, Curbox blocks shorts and websites, One UI does "Nicht stören". Never build the same brake twice.

## Words
Favoriten, Was ansteht, Schlafzeiten, Licht aus (not Schlafenszeit), Aufstehen, Nutzung, Passende Apps, Ablenkende Apps, Ausgeblendete Apps, Atempause, Fokus, Nachtruhe, Gesammelte Benachrichtigungen (tile: Gesammelt), Taste (not Kachel), Sicherung (not Backup), Startbildschirm. Times are always `HH:mm`. All texts live in `res/values/strings.xml`.

## Design tokens
- Dark only, no dynamic colour. Backgrounds `#0A0B0C` (night) to `#1E2429` (day) with raised surfaces `#16191C` to `#252B31`, set for all screens in `CalmTheme`; text `#E8EAED`, muted `#B4B8BE`. Every text/background pair stays ≥ 7:1 (`ContrastTest`).
- Rows 58 dp, 24 dp edge margin (`Dimens.kt`). Top ~38 % passive (clock, date, next appointment, screen time), bottom ~62 % interactive.
- One font weight and no extra letter spacing; only the clock is light. Untinted icons fall back to black, so always set a tint.
- One filled button per page (`PrimaryButton`), menus via `MenuAbove`, undo via `UndoSnackbar`.

## 120 Hz Compose rules
1. No full-screen offscreen layers: `CompositingStrategy.Offscreen` + `BlendMode.DstIn` fades are forbidden. Fade list edges per item via `graphicsLayer { alpha = … }`.
2. Alphabet bar: `Modifier.systemGestureExclusion` only while the bar is idle or being scrubbed, off during normal list scrolling; respect a 6 dp touch slop.
3. All UI models are `@Immutable` and never hold `Drawable`/`Bitmap`. Icons load async into a memory cache capped at 3 MB.
4. No `material-icons-extended`. Icons are hand-written monochrome outline vector XMLs.
5. The breath runs on raw frame time (`Breath.kt`), not on Compose animations: those follow the system's animation scale and drift away from the label.

## Coding with Claude Code and Codex
- **Scope.** Check the branch, local diff, relevant call sites and tests. Preserve unrelated edits. Before a risky change, state the expected behaviour and a case that would disprove your approach.
- **Implementation.** Follow nearby patterns. Make the smallest complete change, including the failure path. Keep unrelated refactors and new dependencies out unless the task needs them.
- **Evidence.** Reproduce bugs before fixing them when possible. Derive the expected result independently, run a focused check, then follow Build & verify. Never weaken a test to get a pass. Review the final diff for unrelated files and sensitive data.
- **Speak up.** Flag material risks, missing evidence or conflicting requirements early. Explain impact and recommend a safer option. Ask only for a consequential choice or a required approval. Separate pre-existing failures from regressions.
- **Context.** Keep output short. If two attempts fail in the same way, revisit assumptions and offer a fresh chat if useful. Hand over goal, branch and commit, local edits, reproduction, checks and next step. Never clear the session automatically.
- **Project example.** For a lifecycle fix, simulate an empty usage result while locked. The last valid value must survive. Report emulator checks separately from gestures tested on a physical phone.

## Architecture
Single module `:app`, package `io.github.skavos.calmlauncher`:

```
core/designsystem/   palette, theme, typography, shared composables
core/…               small shared utilities
data/<area>/         repositories over Android APIs and DataStore
feature/<area>/      UiState + ViewModel + stateless composables
```

- Manual DI (an `AppContainer` owned by the `Application`), no Hilt/Koin.
- Coroutines + `StateFlow`; persistence with DataStore Preferences only. Settings are backed up as JSON (`SettingsBackup`): only extend the format, old files stay readable.
- Single activity: `CATEGORY_HOME`, `singleTask`, `stateNotNeeded`, `RoleManager.ROLE_HOME`, predictive back enabled; back on the home screen is consumed.
- Versions only in `gradle/libs.versions.toml`. Add a library only when code uses it and nothing in the platform/AndroidX already covers it.
- compileSdk 37.2 (Compose needs ≥ 37.1), **targetSdk 36** (deliberate; raise only with a reviewed behaviour-change check), minSdk 35. Bytecode target 17, built with JDK 21.
- Build order for a feature: `@Immutable` UiState, repository, ViewModel (`StateFlow`), JVM unit tests, then stateless composables with `@Preview`, collected via `collectAsStateWithLifecycle()`. Keep logic in plain Kotlin so it is testable on the JVM (no Robolectric unless unavoidable).
- Small, focused commits. Never edit anything under `build/`.

## Build & verify
The cloud sandbox has **no Android SDK**; do not try to install it. Verification happens in GitHub Actions:

| Workflow | When | What |
|---|---|---|
| `ci.yml` | pull requests, pushes to `master` | `./gradlew assembleDebug testDebugUnitTest lintDebug`, then an unsigned R8 `assembleRelease` |
| `ui-check.yml` | pull requests, manual | walks through the release build on an emulator, with screenshots, texts, timings and crashes in the log |
| `release.yml` | tag `v*` or manual with a version | signed APK as a GitHub release, installed and updated via Obtainium |

- Feature-branch pushes run CI only through their pull request. Only report a step as done once CI is green.
- Check: `gh api "repos/Skavos/calm-launcher/commits/<sha>/check-runs"`. For a failure read the full job log (the check-run id is the job id) and grep for `What went wrong`: `gh api repos/Skavos/calm-launcher/actions/jobs/<id>/logs > <scratchpad>/ci.log`.
- Pure Kotlin logic (no `android.*`/`androidx.*` imports except `@Immutable`) can be compiled and tested locally with a downloaded `kotlinc` + JUnit jars from Maven Central; ViewModels too, with two tiny stubs (`androidx.lifecycle.ViewModel` with a `viewModelScope` on `Dispatchers.Main.immediate`). Compose and Android code are only verified in CI.
- Signing: debug builds use the committed, non-secret `app/debug.keystore`. The release key lives only in GitHub secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`); never commit it.

## Where to find what
- `README.md`: what Calm does, installation
- `docs/EINRICHTUNG.md`: setup on the phone, step by step, for the user
- `docs/ENTSCHEIDUNGEN.md`: decisions with reasons, rejected ideas, studies, past bugs. **Read the section for the area before changing it.**
