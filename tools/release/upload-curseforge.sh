#!/usr/bin/env bash
# Upload one jar to the CurseForge project via the author Upload API.
#   tools/release/upload-curseforge.sh <jar> <mc-version: 1.21.1> <changelog.md> [release|beta|alpha]
# The token is never passed on the command line: it is read from $CF_TOKEN_FILE (a header file
# "X-Api-Token: ...", mode 600) or, if unset, fetched from the AI vault on us at run time.
set -euo pipefail
JAR=$1 MC=$2 CHANGELOG=$3 RELEASE=${4:-beta}
PROJECT_ID=1867124             # if-souls-wireless-surge
VAULT_ID=eb016147-4d5c-43d3-954f-cc77b3f023db

# CurseForge game-version ids (from /api/game/versions, 2026-12-09).
case "$MC" in
  1.21.1) VERSIONS='[11779, 10150, 11135, 9638, 9639]'; LOADER=NeoForge ;;  # 1.21.1, NeoForge, Java 21, Client, Server
  1.20.1) VERSIONS='[9990, 7498, 8326, 9638, 9639]';    LOADER=Forge ;;     # 1.20.1, Forge, Java 17, Client, Server
  26.1.2) VERSIONS='[16082, 10150, 14454, 9638, 9639]'; LOADER=NeoForge ;;  # 26.1.2, NeoForge, Java 25, Client, Server
  *) echo "unknown Minecraft version $MC" >&2; exit 2 ;;
esac

umask 077
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
HDR=${CF_TOKEN_FILE:-}
if [[ -z "$HDR" ]]; then
  HDR=$WORK/hdr
  ssh -o BatchMode=yes linus@us.a "~/bin/bw-ai-2026.8 get password $VAULT_ID" 2>/dev/null \
    | { read -r token || true; printf 'X-Api-Token: %s\n' "$token"; } > "$HDR" || true
  [[ -s "$HDR" ]] || { echo "could not fetch the CurseForge token" >&2; exit 1; }
fi

VERSION=$(unzip -p "$JAR" 'META-INF/*mods.toml' | sed -n 's/^version *= *"\(.*\)"/\1/p' | head -1)
python3 -I - "$CHANGELOG" "$MC" "$LOADER" "$VERSION" "$RELEASE" "$VERSIONS" > "$WORK/meta.json" <<'PY'
import json, sys
changelog, mc, loader, version, release, versions = sys.argv[1:]
print(json.dumps({
    "changelog": open(changelog, encoding="utf-8").read(),
    "changelogType": "markdown",
    "displayName": f"IF Souls Wireless Surge {version} ({loader} {mc})",
    "gameVersions": json.loads(versions),
    "releaseType": release,
    "relations": {"projects": [
        {"slug": "industrial-foregoing-souls", "type": "requiredDependency"},
    ]},
}))
PY

curl -sS -w '\nHTTP %{http_code}\n' -H @"$HDR" -F "metadata=<$WORK/meta.json" -F "file=@$JAR" \
  "https://minecraft.curseforge.com/api/projects/$PROJECT_ID/upload-file"
