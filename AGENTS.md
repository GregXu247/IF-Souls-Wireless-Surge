# Repository Guidelines

IF Souls Wireless Surge: a NeoForge 1.21.1 addon for Industrial Foregoing Souls adding a wireless soul surge
(accelerator) and a linker tool. `docs/DESIGN.md` is the gameplay source of truth; record design decisions the
user confirms there in the same session. `docs/research/if-souls-internals.md` has the IF Souls internals
(verify against the jar version actually used). Reply to the user in plain Chinese, conclusion first.

## Status

1.0.0 implemented and deployed to the user's ATM10 on dt for play-testing (2026-12-10). Start from
`docs/HANDOFF.md`.

## Build & test

- Same toolchain as the sibling project `/data/linus/projects/SFM_Wireless_Extend` (NeoForge
  ModDevGradle, Gradle wrapper, `gradle/gradle-daemon-jvm.properties` pinning a Gradle-provisioned Temurin 21,
  foojay resolver). Always `export GRADLE_USER_HOME=$HOME/.cache/gradle`. The system OpenJDK 21 on this host
  cannot compile `--release 21`; do not install another JDK.
- `./gradlew build` (compile, unit tests, jar) and `./gradlew runGameTestServer` (in-game tests with real
  IF Souls). Run long commands in the background with a time limit. Gradle exits 0 even when the GameTest
  server fails to start: success is the log line `All N required tests passed`. GameTests live in the dev-only
  `src/gametest` source set; IF Souls / IF / Titanium are `compileOnly` + `localRuntime` (dev runs only).
- Art: `python3 tools/art/surge_art.py` (textures, block model, previews in `/tmp/ifsw-art`) and
  `python3 tools/art/logo.py`; needs numpy + pillow from the user site, so no `-I`.

## Rules

- Player-visible text uses lang keys with matching `en_us` and `zh_cn` entries.
- Balance values (range, etc.) live in a server config with validated bounds.
- IF Souls / Industrial Foregoing / Titanium are external dependencies only, never bundled.
- Conventional Commits. Keep runs, logs and jars untracked.
- Never deploy an untested jar into the user's ATM10 world; back up the world first (see `docs/HANDOFF.md`).
