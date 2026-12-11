#!/usr/bin/env bash
# Upload one jar as a new version of the Modrinth project.
#   tools/release/upload-modrinth.sh <jar> <mc-version: 1.21.1> <changelog.md> [release|beta|alpha]
# The token is never passed on the command line: it is read from $MR_TOKEN_FILE (a header file
# "Authorization: ...", mode 600) or, if unset, fetched from the AI vault on us at run time.
set -euo pipefail
JAR=$1 MC=$2 CHANGELOG=$3 RELEASE=${4:-beta}
PROJECT_ID=hE1kwyC1            # if-souls-wireless-surge
DEP_PROJECT_ID=R6YQjhwo       # industrial-foregoing-souls
VAULT_ID=de02921f-a08f-4d37-be9c-fcb8d374e884
case "$MC" in
  1.21.1|26.1.2) LOADER=neoforge ;;
  1.20.1) LOADER=forge ;;
  *) echo "unknown Minecraft version $MC" >&2; exit 2 ;;
esac

umask 077
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
HDR=${MR_TOKEN_FILE:-}
if [[ -z "$HDR" ]]; then
  HDR=$WORK/hdr
  ssh -o BatchMode=yes linus@us.a "~/bin/bw-ai-2026.8 get password $VAULT_ID" 2>/dev/null \
    | { read -r token || true; printf 'Authorization: %s\n' "$token"; } > "$HDR" || true
  [[ -s "$HDR" ]] || { echo "could not fetch the Modrinth token" >&2; exit 1; }
fi

VERSION=$(unzip -p "$JAR" 'META-INF/*mods.toml' | sed -n 's/^version *= *"\(.*\)"/\1/p' | head -1)
python3 -I - "$CHANGELOG" "$MC" "$LOADER" "$VERSION" "$RELEASE" "$PROJECT_ID" "$DEP_PROJECT_ID" > "$WORK/data.json" <<'PY'
import json, sys
changelog, mc, loader, version, release, project, dep = sys.argv[1:]
print(json.dumps({
    "name": f"{version} ({'Forge' if loader == 'forge' else 'NeoForge'} {mc})",
    "version_number": f"{version}+{mc}",
    "changelog": open(changelog, encoding="utf-8").read(),
    "dependencies": [{"project_id": dep, "dependency_type": "required"}],
    "game_versions": [mc],
    "version_type": release,
    "loaders": [loader],
    "featured": False,
    "project_id": project,
    "file_parts": ["file"],
    "primary_file": "file",
}))
PY

code=$(curl -sS -o "$WORK/resp.json" -w '%{http_code}' -H @"$HDR" -H "User-Agent: GregXu247/IF-Souls-Wireless-Surge (release script)" \
  -F "data=<$WORK/data.json;type=application/json" -F "file=@$JAR;type=application/java-archive" \
  https://api.modrinth.com/v2/version)
python3 -I -c 'import json,sys; d=json.load(open(sys.argv[1])); print(sys.argv[2], d.get("id") or d)' "$WORK/resp.json" "HTTP $code"
[[ "$code" == 200 ]]
# The v2 API has no per-version environment; without it the project shows "unknown" sides.
VERSION_ID=$(python3 -I -c 'import json,sys; print(json.load(open(sys.argv[1]))["id"])' "$WORK/resp.json")
env_code=$(curl -sS -o /dev/null -w '%{http_code}' -X PATCH -H @"$HDR" -H "User-Agent: GregXu247/IF-Souls-Wireless-Surge (release script)" \
  -H 'Content-Type: application/json' --data '{"environment":"client_and_server"}' "https://api.modrinth.com/v3/version/$VERSION_ID")
echo "environment client_and_server: HTTP $env_code"
