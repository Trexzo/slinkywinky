#!/usr/bin/env bash
# R861: first-party C++ Item ESP on a real singleplayer EntityItem fixture.
# No user game profile, original ClickGUI, normal-world spawn or manual input.
set -euo pipefail
export SLINKYWINKY_R861_ITEM_CI=1
log="${RUNNER_TEMP:-/tmp}/r861-real-item-esp.log"
echo "R861_REAL_ITEM_TEST_LOG=$log"
timeout --signal=TERM 600s gradle --no-daemon -p experimental/forge189 \
    -Pr861RealItemEspCi runClient --stacktrace > "$log" 2>&1 &
game_pid=$!
cleanup(){
    if kill -0 "$game_pid" 2>/dev/null; then
        kill "$game_pid" 2>/dev/null || true
    fi
}
trap cleanup EXIT
fail(){
    echo "R875_REAL_ITEM_ESP_ACCEPTANCE_FAIL $*" >&2
    tail -n 100 "$log" >&2 || true
    return 1
}
await_marker(){
    local marker="$1" bound="$2" i
    for ((i=0;i<bound;i++)); do
        if grep -Fq "$marker" "$log" 2>/dev/null; then
            echo "R861_REAL_GAME_MARKER_FOUND $marker"
            return 0
        fi
        if ! kill -0 "$game_pid" 2>/dev/null; then
            fail "Minecraft terminated before $marker"
            return 1
        fi
        sleep 1
    done
    fail "missing real client/native receipt $marker"
    return 1
}
await_marker "R861_REAL_ITEM_CI_SOURCE_GATE_PASS" 380
await_marker "R880_EXACT_R300_ITEM_CI_ADMISSION status=PASS" 60
await_marker "R304_LOCAL_WORLD_REQUESTED" 120
await_marker "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED" 120
await_marker "R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY" 150
await_marker "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS" 120
await_marker "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS" 120
wait "$game_pid"
# R1016: independent exact Forge source/JNI/GL provenance verification.
python3 tools/verify_r1016_esp_receipts.py --profile item "$log"
export R861_LOG="$log"
python3 - <<'PY'
import os,pathlib,re
data=pathlib.Path(os.environ["R861_LOG"]).read_text(
    encoding="utf-8",errors="replace")
markers=[
 "R861_REAL_ITEM_CI_SOURCE_GATE_PASS",
 "R880_EXACT_R300_ITEM_CI_ADMISSION status=PASS",
 "R304_LOCAL_WORLD_REQUESTED",
 "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_REQUESTED",
 "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED",
 "R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY",
 "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS",
 "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS",
]
at=0
for marker in markers:
    where=data.find(marker,at)
    if where<0:
        raise SystemExit("R875_REAL_ITEM_ESP_FAIL missing/out-of-order "+marker)
    at=where+len(marker)
if any(marker in data for marker in (
 "R861_REAL_ITEM_SOURCE_ABORT","R862_REAL_ITEM_ESP_GL_ABORT",
 "R304_ENTITY_RENDER_FAIL","R303_CHEST_RENDER_FAIL",
 "R768_REAL_CHEST_GUI_JNI_GL_CI_PASS")):
    raise SystemExit("R875_REAL_ITEM_ESP_FAIL aborted/conflicting trial")
native=re.search(r"R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY nativeRows=(\d+) rawDrops=(\d+)",data)
render=re.search(r"R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS frames=64 latestItemRows=(\d+)",data)
if (not native or int(native.group(1))<1 or int(native.group(2))<1 or
    not render or int(render.group(1))<1):
    raise SystemExit("R875_REAL_ITEM_ESP_FAIL absent real native Item rows")
quantity=re.search(
    r"R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS positiveRows=(\d+) maxQuantity=(\d+)",data)
if (not quantity or int(quantity.group(1))!=1 or int(quantity.group(2))!=3 or
    "source=real_R298_cpp nativeRowsVerified=1" not in data or
    "originalItemText=UNVERIFIED" not in data):
    raise SystemExit("R965_REAL_ITEM_ESP_COUNT_MISMATCH_OR_UNVERIFIED_SOURCE")
if ("nativeController=R298 glError=0" not in data or
    "integratedItemFixtureWrites=1 itemEspWorldWrites=0" not in data or
    "originalEvent18=UNVERIFIED" not in data or
    "originalCommercialRenderer=UNVERIFIED" not in data):
    raise SystemExit("R875_REAL_ITEM_ESP_FAIL incorrect source provenance")
print("R875_REAL_MINECRAFT_189_ITEM_ESP_NONEMPTY_JNI_GL_PASS "+
      "nativeItemRows="+native.group(1)+
      " drawnItemRows="+render.group(1)+
      " mergedStackQuantity="+quantity.group(2)+
      " glError=0 originalRenderer=UNVERIFIED")
PY
