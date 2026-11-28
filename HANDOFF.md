# Handoff — Rapid Pi (Pi-Bolt) session

## Repository

Rapid Pi is an independent fork of [Pi](https://github.com/earendil-works/pi) (`v1.5.0`) compiled ahead-of-time to native machine code (x86-64/ARM64) via a patched Bun/JavaScriptCore (B3/Air). No Node.js/Bun/JIT required at launch. Same commands, sessions, settings, providers, extensions as Pi.

- Version: `1.1.4` (`VERSION`)
- Default branch: `main`, in sync with `origin/main`
- All remote branches (`master`, `pi-bolt`, `feat/android-github-rest-tools`, `feat/ci-runner-settings`) are merged into `main`

## What was done in this session

### 1. Project memory files created (`.memory/`)
Replaced the stale `.memory/project.md` (which described an unrelated Rust/Waku app) with accurate docs:

| File | Contents |
|---|---|
| `project.md` | What this repo is; pointers to current memory files |
| `workspace-architecture.md` | Monorepo layout (12 packages), path aliases, key dirs, dependency flow, generated files |
| `runtime-design.md` | AOT compiler, build pipeline, executable layout, launch, JIT on/off, platform ports, limitations |
| `features-interfaces.md` | Features, ACP (`--acp`) and MCP (`--mcp`), built-in tools, extensions/plugins, `rapid-pi doctor` |
| `build-process.md` | Two-stage build, scripts/options, training profiles, packaging, tests, root npm scripts |
| `development-guide.md` | TS/Chord v2 style rules, commands, git/changelog conventions, testing |
| `git-status.md` | Branch/merge status, recent commits, version, CI failure history |

`AGENTS.md` updated: added a "Project Memory (`.memory/`)" section instructing to read `.memory/` before work and keep it in sync on architecture/build/feature/interface/git changes.

### 2. Android CI runner settings feature (merged to `main`)
Added Settings > Advanced > CI/build runner so the Android app can dispatch heavy tasks (compiled builds, test suites) to CI instead of only this phone.

Files:
- `android/app/src/main/kotlin/opensec/pibolt/app/data/CiRunner.kt` (new) — `CiRunnerConfig`, `CiRunnerProvider` (GitHub/CircleCI/SelfHosted/None), `CiTestResult`, `CiRunnerInfo`
- `android/app/src/main/kotlin/opensec/pibolt/app/data/SettingsStore.kt` — `ciRunner` field in `AppSettings` + JSON encode/decode
- `android/app/src/main/kotlin/opensec/pibolt/app/engine/EngineApi.kt` — `ciRunnerInfo(): CiRunnerInfo`
- `android/app/src/main/kotlin/opensec/pibolt/app/engine/LocalEngine.kt` — implements `ciRunnerInfo()` from settings
- `android/app/src/main/kotlin/opensec/pibolt/app/ui/settings/CiRunnerSection.kt` (new) — Settings row + sheet (provider choice, token entry, test connection, last result, selected runner)
- `android/app/src/main/kotlin/opensec/pibolt/app/ui/settings/SettingsIndex.kt` — `"ci-runner"` entry under `SettingsGroup.Advanced`
- `android/app/src/main/kotlin/opensec/pibolt/app/ui/settings/SettingsScreen.kt` — CI runner row in Advanced group

Default provider: GitHub Actions (already configured, no setup). Circle CI and self-hosted optional.

### 3. CI compile fixes (iterative, all on `main`)
Fixed `android-debug` Kotlin compile errors:
- `SettingsStore.kt`: `when(it)` → `when (result)` with explicit param + null branch; fixed `it.removePrefix("failed:")` on nullable `CiTestResult?`; restored dropped `spend = SpendLimits(` line
- `CiRunnerSection.kt`: replaced nested `to` chaining (`Pair<Pair<Pair<...>>>` not destructurable past component2) with `Triple`; added missing imports (`Box`, `background`, `size`, `width`, `rememberModalBottomSheetState`, `getValue`/`setValue`); removed invalid `containerColor` param from `TextFieldDefaults.colors()`; fixed wrong `CiRunner.<Class>` import paths (no `CiRunner` subpackage — classes are in `opensec.pibolt.app.data`); fixed `settings` vs `appSettings` reference

### 4. Android debug workflow fixes (`.github/workflows/android-debug.yml`)
- Added `--exclude-pre-releases` to `gh release list` so engine pack tag resolves to `v1.1.2` (Packed Engine with `rapid-pi-engine-pack.zip`) instead of `android-v9` (pre-release, no zip asset, caused `curl 404`)
- Changed debug APK artifact upload condition from `if: github.event_name == 'pull_request'` to `if: always()` so artifacts upload on manual `workflow_dispatch` too

## Android engine availability issue (user's question)

**Symptom:** "This phone can not run engine" / engine unavailable on a cloned app variant.

**Cause:** `applicationId` was changed (cloned package). The engine's glibc is compiled with hardcoded prefix `/data/data/in.opensec.rapidpi/files/usr`. `EnginePrefix.engineUnavailableReason()` checks `manifest.prefix == EnginePaths.prefixFor(applicationId).path`. A different packageId → different data dir → mismatch → engine disabled.

**Checks in `engineUnavailableReason` (EnginePrefix.kt):**
1. Phone not arm64-v8a → "needs a 64-bit ARM phone"
2. Android < 10 (API 29) → "needs Android 10 or newer"
3. Engine pack not in APK → "build does not include the engine"
4. App id mismatch → "made for another app id. Install the release build" ← likely cause
5. Work profile / secondary user → "runs only in phone owner's main profile"

**Solution:** Use `applicationId = "in.opensec.rapidpi"` (release build). If chats must be preserved, back up `HOME/.pi/agent/sessions/` before uninstalling the clone, then restore after installing the release build.

## Git state

- Branch: `main`, clean working tree
- Last commit: `57860ad65 docs(memory): update git-status with artifact upload fix`
- `feat/ci-runner-settings` merged into `main` (fast-forward)
- Nothing pending merge

## Next steps (if continuing)

- Rerun `android-debug` workflow to confirm debug APK builds and artifact uploads on `workflow_dispatch`
- Consider making `versions.env` engine pin dynamic (currently `ENGINE_VERSION=1.1.2` hardcoded for reproducible builds)
- Add actual Circle CI / self-hosted test connection logic in `CiRunnerSheet` (currently a TODO stub)
- Back up Android session data before any packageId change if preserving chats
