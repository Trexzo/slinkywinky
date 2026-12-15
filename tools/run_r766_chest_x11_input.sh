#!/usr/bin/env bash
# R766-R780: actual OS X11 input into real Minecraft 1.8.9.
# The ONLY world edit is a CI-only integrated-server chest fixture.
# These are XTEST AUTOMATED events, never physical human input.
set -euo pipefail
export SLINKYWINKY_R751_CHEST_GUI=1
log="${RUNNER_TEMP:-/tmp}/r766-real-minecraft-chest-gui.log"
echo "R766_CHEST_CI_GAME_LOG=$log"
timeout --signal=TERM 600s gradle --no-daemon -p experimental/forge189 \
    -Pr766ChestEspGuiX11Ci runClient --stacktrace > "$log" 2>&1 &
game_pid=$!
cleanup(){
    if kill -0 "$game_pid" 2>/dev/null; then
        kill "$game_pid" 2>/dev/null || true
    fi
}
trap cleanup EXIT
fail(){
    echo "R780_REAL_FORGE_CHEST_GUI_ACCEPTANCE_FAIL $*" >&2
    tail -n 120 "$log" >&2 || true
    return 1
}
await_marker(){
    local marker="$1" bound="$2" i
    for ((i=0;i<bound;i++)); do
        if grep -Fq "$marker" "$log" 2>/dev/null; then
            echo "R766_NATIVE_MINECRAFT_MARKER_FOUND $marker"
            return 0
        fi
        if ! kill -0 "$game_pid" 2>/dev/null; then
            fail "Minecraft terminated before $marker"
            return 1
        fi
        sleep 1
    done
    fail "missing actual Minecraft marker $marker"
    return 1
}
# The Java client starts its own local server with R303's original path.
# One SERVER-TICK write installs a real BlockChest + TileEntityChest.
# The R300 sampler and R297 first-party C++ JNI must then see >0 rows.
await_marker "R751_CHEST_GUI_TEMP_GATE_PASS" 380
await_marker "R790_EXACT_R300_CHEST_CI_ADMISSION status=PASS" 60
# R801: the virtual X11 window must have focus before the isolated
# server can reliably produce a live native-world chest fixture receipt.
await_marker "R303_LOCAL_WORLD_REQUESTED" 120
window=""
for ((i=0;i<40;i++)); do
    window="$(xdotool search --onlyvisible --name '[Mm]inecraft' | tail -n 1 || true)"
    [[ -n "$window" ]] && break
    sleep 1
done
[[ "$window" =~ ^[0-9]+$ ]] || fail "No actual Minecraft LWJGL X11 window"
echo "R766_ACTUAL_MINECRAFT_LWJGL_X11_WINDOW_FOUND id=$window"
xdotool windowfocus --sync "$window"
printf 'R801_REAL_CHEST_X11_FOCUSED_BEFORE_NATIVE_ROWS window=%s automatedOsInput=1 physicalInputVerified=0\n' "$window"
await_marker "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_STAGED" 120
await_marker "R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY" 150
# R895: actual X11 keyboard focus may not mean Minecraft has acquired
# its in-game LWJGL input grab. One CI-only automated right-click
# requests that grab before F4. The GUI action remains the later,
# separately witnessed left-click. No manual/human input is claimed.
xdotool mousemove --window "$window" 12 12
xdotool click --clearmodifiers 3
printf 'R895_REAL_CHEST_X11_FOCUS_GRAB_REQUESTED window=%s automatedOsInput=1 physicalInputVerified=0\n' "$window"
sleep 0.45
xdotool keydown --clearmodifiers F4
sleep 0.35
xdotool keyup --clearmodifiers F4
await_marker "R752_REAL_MINECRAFT_CHEST_GUI_OPENED" 35
geom="$(xdotool getwindowgeometry --shell "$window")"
width="$(printf '%s\n' "$geom" | sed -n 's/^WIDTH=//p')"
height="$(printf '%s\n' "$geom" | sed -n 's/^HEIGHT=//p')"
[[ "$width" =~ ^[0-9]+$ && "$height" =~ ^[0-9]+$ ]] || fail "Bad actual Minecraft viewport"
((width>=480 && height>=320)) || fail "Chest GUI viewport too small"
xdotool mousemove --window "$window" "$((width/2))" "$((height/2+2))"
sleep 0.35
xdotool click --clearmodifiers 1
await_marker "R752_REAL_MINECRAFT_CHEST_GUI_CLICK_ACK" 35
await_marker "R754_REAL_FORGE_NATIVE_CHEST_GUI_64_FRAMES_PASS" 120
await_marker "R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS" 30
wait "$game_pid"
# R1016: independent exact Forge source/JNI/GL provenance verification.
python3 tools/verify_r1016_esp_receipts.py --profile chest "$log"
export R766_LOG="$log"
python3 - <<'PY'
import os,pathlib,re
data=pathlib.Path(os.environ["R766_LOG"]).read_text(
    encoding="utf-8",errors="replace")
markers=[
 "R751_CHEST_GUI_TEMP_GATE_PASS",
 "R790_EXACT_R300_CHEST_CI_ADMISSION status=PASS",
 "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_REQUESTED",
 "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_STAGED",
 "R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY",
 "R752_REAL_MINECRAFT_CHEST_GUI_OPENED",
 "R752_REAL_MINECRAFT_CHEST_GUI_CLICK_ACK",
 "R754_REAL_FORGE_NATIVE_CHEST_GUI_64_FRAMES_PASS",
 "R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS",
]
at=0
for marker in markers:
    where=data.find(marker,at)
    if where<0:raise SystemExit(
        "R780_REAL_FORGE_CHEST_GUI_FAIL missing/late "+marker)
    at=where+len(marker)
if any(marker in data for marker in (
 "R766_REAL_CHEST_GUI_CI_FIXTURE_ABORT",
 "R768_REAL_CHEST_GUI_JNI_GL_CI_ABORT",
 "R733_REAL_FORGE_GUI_CI_SIMULATED_CLICK_SUBMITTED",
)):
    raise SystemExit("R780_REAL_FORGE_CHEST_GUI_FAIL abort/synthetic callback")
native=re.search(r"R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY chestRows=(\d+)",data)
if not native or int(native.group(1))<1:
    raise SystemExit("R780_REAL_FORGE_CHEST_GUI_FAIL no genuine positive JNI source")
positive=re.search(r"R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS "+
    r"frames=64 latestRows=(\d+)",data)
if not positive or int(positive.group(1))<1:
    raise SystemExit("R780_REAL_FORGE_CHEST_GUI_FAIL no native Chest rows")
verified=re.search(r"glError=0 verifiedGlRows=(\d+)",data)
if not verified or int(verified.group(1))!=int(positive.group(1)):
    raise SystemExit("R784_REAL_FORGE_CHEST_GL_ERROR_OR_ROWS_MISMATCH")
if ("nativeController=R297 openGlSubmitted=1" not in data or
    "glError=0 verifiedGlRows=" not in data or
    "automatedX11Input=1 physicalClickVerified=0" not in data or
    "fixtureWorldWrite=1 chestModuleWorldWrites=0" not in data or
    "originalCommercialGui=UNVERIFIED" not in data):
    raise SystemExit("R780_REAL_FORGE_CHEST_GUI_FAIL provenance mismatch")
print("R780_REAL_MINECRAFT_189_CHEST_GUI_NONEMPTY_GL_PASS "+
      "nativeR297=1 clientChestRows="+positive.group(1)+
      " automatedX11Input=1 manualInputVerified=0 "+
      "pixelParity=UNVERIFIED originalClient=UNVERIFIED")
PY
