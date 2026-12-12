# Repository Guidelines

IF Souls Wireless Surge: a NeoForge 1.21.1 addon for Industrial Foregoing Souls adding a wireless soul surge
(accelerator) and a linker tool. `docs/DESIGN.md` is the gameplay source of truth; record design decisions the
user confirms there in the same session. `docs/research/if-souls-internals.md` has the IF Souls internals
(verify against the jar version actually used). Reply to the user in plain Chinese, conclusion first.

## Status

1.0.0 released as Beta on CurseForge, Modrinth and GitHub for 1.21.1 and 1.20.1 (2026-12-11); deployed to the user's ATM10 on dt. Start from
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

## Branches

`main` = Minecraft 1.21.1 NeoForge; `mc/1.20.1` = 1.20.1 Forge (MDG Legacy, Java 17, IF Souls 1.20.1-1.0.9),
checked out as a worktree in `.claude/worktrees/mc-1.20.1`. IF Souls has no other lines (no 26.x). In 1.20.1
the soul network holds no souls: they sit in Soul Laser Bases (`surge/IFSouls.useSoul`). Port gameplay fixes
to both branches; data folders are plural on 1.20.1 (`recipes`, `loot_tables`, `tags/blocks`, `forge:` tags).

## Releasing

1. Bump `mod_version` on every branch, run `./gradlew clean build runGameTestServer` on each and check the log
   line. Jars are named `ifsouls_wireless_surge-<mc>-<version>.jar`.
2. Write `docs/release/changelog-<version>.md`, then upload each jar with
   `tools/release/upload-curseforge.sh <jar> <mc> <changelog> [beta|release]` (CurseForge project 1867124) and
   `tools/release/upload-modrinth.sh <jar> <mc> <changelog> [beta|release]` (Modrinth rejected the project
   on 2026-12-13 under its AI-content rule 6.2b and asked not to resubmit, so skip it; tokens are
   fetched from the AI vault on us at run time, never put on the command line). New Modrinth versions also
   need `environment` = client_and_server (v3 API) so the project shows "client and server".
3. Tag each branch `v<version>+mc<mc>` and push the tags. Ask the user before uploading: it publishes.

## Rules

- Player-visible text uses lang keys with matching `en_us` and `zh_cn` entries.
- Balance values (range, etc.) live in a server config with validated bounds.
- IF Souls / Industrial Foregoing / Titanium are external dependencies only, never bundled.
- Conventional Commits. Keep runs, logs and jars untracked.
- Never deploy an untested jar into the user's ATM10 world; back up the world first (see `docs/HANDOFF.md`).
