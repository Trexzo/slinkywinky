#!/usr/bin/env bash
# R1022-R1024: genuine Forge 1.8.9 WorldClient dummy player -> C++ JNI
# R299 read-only source rows -> actual OpenGL. The player is a CI fixture,
# NOT a network-connected remote player or commercial original client.
set -euo pipefail
export SLINKYWINKY_R1022_PLAYER_CI=1
log="${RUNNER_TEMP:-/tmp}/r1022-real-minecraft-player-esp.log"
echo "R1022_REAL_PLAYER_ESP_GAME_LOG=$log"
timeout --signal=TERM 600s gradle --no-daemon -p experimental/forge189 \
    -Pr1022RealPlayerEspCi runClient --stacktrace > "$log" 2>&1 &
game_pid=$!
cleanup(){
    if kill -0 "$game_pid" 2>/dev/null; then
        kill "$game_pid" 2>/dev/null || true
    fi
}
trap cleanup EXIT
fail(){
    echo "R1024_REAL_PLAYER_ESP_ACCEPTANCE_FAIL $*" >&2
    tail -n 120 "$log" >&2 || true
    return 1
}
await_marker(){
    local marker="$1" bound="$2" i
    for ((i=0;i<bound;i++)); do
        if grep -Fq "$marker" "$log" 2>/dev/null; then
            echo "R1022_REAL_MINECRAFT_MARKER_FOUND $marker"
            return 0
        fi
        if ! kill -0 "$game_pid" 2>/dev/null; then
            fail "Minecraft terminated before $marker"
            return 1
        fi
        sleep 1
    done
    fail "missing actual native Player ESP evidence $marker"
    return 1
}
await_marker "R1022_REAL_PLAYER_ESP_CI_SOURCE_GATE_PASS" 380
await_marker "R1022_EXACT_R300_PLAYER_CI_ADMISSION status=PASS" 60
await_marker "R304_LOCAL_WORLD_REQUESTED" 120
await_marker "R1022_REAL_CLIENT_PLAYER_FIXTURE_INSERTED" 120
await_marker "R1022_REAL_CPP_JNI_PLAYER_SOURCE_ROWS_READY" 150
await_marker "R1023_REAL_JNI_PLAYER_HEALTH_PASS" 150
await_marker "R1024_REAL_MINECRAFT_189_PLAYER_ESP_JNI_GL_CI_PASS" 150
wait "$game_pid"
export R1022_GAME_LOG="$log"
python3 - <<'PY'
import os,pathlib,re
data=pathlib.Path(os.environ["R1022_GAME_LOG"]).read_text(
    encoding="utf-8",errors="replace")
markers=[
 "R1022_REAL_PLAYER_ESP_CI_SOURCE_GATE_PASS",
 "R1022_EXACT_R300_PLAYER_CI_ADMISSION status=PASS",
 "R304_LOCAL_WORLD_REQUESTED",
 "R1022_REAL_CLIENT_PLAYER_FIXTURE_INSERTED",
 "R1022_REAL_CPP_JNI_PLAYER_SOURCE_ROWS_READY",
 "R1023_REAL_JNI_PLAYER_HEALTH_PASS",
 "R1024_REAL_MINECRAFT_189_PLAYER_ESP_JNI_GL_CI_PASS",
]
at=0
for marker in markers:
    where=data.find(marker,at)
    if where<0:raise SystemExit(
        "R1024_REAL_PLAYER_ESP_FAIL missing/late "+marker)
    at=where+len(marker)
if any(marker in data for marker in (
 "R1022_REAL_PLAYER_ESP_FIXTURE_ABORT",
 "R1024_REAL_PLAYER_ESP_GL_ABORT",
 "R304_ENTITY_RENDER_FAIL",
 "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS",
 "R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS",
 "originalCommercialRenderer=VERIFIED",
)):
    raise SystemExit("R1024_REAL_PLAYER_ESP_FAIL abort/conflicting profile")
source=re.search(
    r"R1022_REAL_CPP_JNI_PLAYER_SOURCE_ROWS_READY nativeRows=(\d+) rawPlayers=(\d+)",data)
health=re.search(
    r"R1023_REAL_JNI_PLAYER_HEALTH_PASS positiveRows=(\d+) normalizedHealth=([0-9.]+) normalizedAbsorption=([0-9.]+) hurtTime=(\d+)",data)
render=re.search(
    r"R1024_REAL_MINECRAFT_189_PLAYER_ESP_JNI_GL_CI_PASS frames=64 latestPlayerRows=(\d+)",data)
if (not source or not health or not render or
    int(source.group(1))!=1 or int(source.group(2))<2 or
    int(health.group(1))!=1 or int(health.group(4))>10 or
    abs(float(health.group(2))-(14/22))>.01 or
    abs(float(health.group(3))-(2/12))>.01 or
    int(render.group(1))!=1):
    raise SystemExit("R1024_REAL_PLAYER_ESP_FAIL first-party R299 health/row mismatch")
if ("nativeController=R299 glError=0" not in data or
    "clientFixtureWrites=1 playerEspWorldWrites=0" not in data or
    "syntheticClientPlayer=1 originalEvent18=UNVERIFIED" not in data or
    "originalCommercialRenderer=UNVERIFIED" not in data):
    raise SystemExit("R1024_REAL_PLAYER_ESP_FAIL provenance mismatch")
print("R1032_REAL_PLAYER_HURT_DECAY_ACCEPTED observedHurtTime="+
      health.group(4)+" animationCanDecayToZero=1 nativeR299=1")
print("R1024_REAL_MINECRAFT_189_PLAYER_NATIVE_JNI_GL_PASS "+
      "nativeR299=1 frames=64 nonemptyRows=1 health=14/22 "+
      "clientOnlyFixture=1 networkPlayerVerified=0 "+
      "originalCommercialClient=UNVERIFIED")
PY
