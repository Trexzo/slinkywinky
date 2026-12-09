#!/usr/bin/env bash
# R738: sends XTEST keyboard and pointer events to real Minecraft LWJGL 2
# under a private Xvfb server. These are AUTOMATED OS events, not human input.
set -euo pipefail
export SLINKYWINKY_R717_NO_HURT_GUI=1
log="${RUNNER_TEMP:-/tmp}/r738-real-minecraft-x11.log"
echo "R738_OS_TEST_LOG=$log"
timeout --signal=TERM 600s gradle --no-daemon -p experimental/forge189 \
    -Pr738NoHurtCamOsInputCi runClient --stacktrace > "$log" 2>&1 &
client_pid=$!
cleanup(){
    if kill -0 "$client_pid" 2>/dev/null; then
        kill "$client_pid" 2>/dev/null || true
    fi
}
trap cleanup EXIT
fail(){
    echo "R738_REAL_FORGE_OS_INPUT_ACCEPTANCE_FAIL $*" >&2
    tail -n 100 "$log" >&2 || true
    return 1
}
await_marker(){
    local marker="$1" bound="$2" i
    for ((i=0;i<bound;i++)); do
        if grep -Fq "$marker" "$log" 2>/dev/null; then
            echo "R738_OS_MARKER_FOUND $marker"
            return 0
        fi
        if ! kill -0 "$client_pid" 2>/dev/null; then
            fail "Minecraft terminated before $marker"
            return 1
        fi
        sleep 1
    done
    fail "missing exact Java game marker $marker"
    return 1
}
# R801: the first actual Minecraft game window must be focused BEFORE
# waiting for client gameplay readiness. The previous order deadlocked
# when the integrated world paused on the unfocused virtual display.
await_marker "R738_REAL_FORGE_GUI_CI_LOCAL_WORLD_REQUESTED" 420
window=""
for ((i=0;i<40;i++)); do
    window="$(xdotool search --onlyvisible --name '[Mm]inecraft' | tail -n 1 || true)"
    [[ -n "$window" ]] && break
    sleep 1
done
[[ "$window" =~ ^[0-9]+$ ]] || fail "No visible Minecraft LWJGL X11 window"
echo "R738_ACTUAL_LWJGL_X11_WINDOW_FOUND id=$window"
xdotool windowfocus --sync "$window"
printf 'R801_REAL_MINECRAFT_X11_FOCUSED_BEFORE_READY window=%s automatedOsInput=1 physicalInputVerified=0\n' "$window"
await_marker "R738_REAL_FORGE_OS_INPUT_READY" 120
# R895: X11 keyboard focus alone is not always enough for Minecraft 1.8.9.
# The LWJGL window can own X focus while the game still has not acquired
# Minecraft's inGameHasFocus/grab. This one CI-only automated right-click
# requests in-game focus without invoking the GUI or emitting a module write.
# It is not physical user input, and is never sent in an ordinary game.
xdotool mousemove --window "$window" 12 12
xdotool click --clearmodifiers 3
printf 'R895_REAL_MINECRAFT_OS_FOCUS_GRAB_REQUESTED window=%s automatedOsInput=1 physicalInputVerified=0\n' "$window"
sleep 0.45
# LWJGL Keyboard gets the real X11 focus path; there is no JNI
# or GuiScreen.actionPerformed invocation by this driver.
xdotool keydown --clearmodifiers F6
sleep 0.35
xdotool keyup --clearmodifiers F6
await_marker "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED" 30
await_marker "R718_REAL_FORGE_GUI_OPENED noFieldWrites=1" 30

geom="$(xdotool getwindowgeometry --shell "$window")"
width="$(printf '%s\n' "$geom" | sed -n 's/^WIDTH=//p')"
height="$(printf '%s\n' "$geom" | sed -n 's/^HEIGHT=//p')"
[[ "$width" =~ ^[0-9]+$ && "$height" =~ ^[0-9]+$ ]] || fail "Invalid Minecraft window geometry"
((width>=480 && height>=320)) || fail "Minecraft GUI viewport too small"
# Genuine vanilla button coordinates: width/2-106 .. +106,
# height/2-9 .. +13. The center is safe for any GUI scale.
xdotool mousemove --window "$window" "$((width/2))" "$((height/2+2))"
sleep 0.4
xdotool click --clearmodifiers 1
await_marker "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK" 30
await_marker "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS" 100

# Real Minecraft closes only after the actual renderer restores the field.
wait "$client_pid"
export R738_LOG="$log"
python3 - <<'PY'
import os,pathlib
data=pathlib.Path(os.environ["R738_LOG"]).read_text(
    encoding="utf-8",errors="replace")
markers=[
 "R717_NO_HURT_CAM_REAL_FORGE_GUI_TEMP_GATE_PASS",
 "R738_REAL_FORGE_GUI_CI_LOCAL_WORLD_REQUESTED",
 "R738_REAL_FORGE_OS_INPUT_READY",
 "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED",
 "R718_REAL_FORGE_GUI_OPENED noFieldWrites=1",
 "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK",
 "R718_REAL_FORGE_NO_HURT_CAM_GUI_CLICK_ACK",
 "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS",
 "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS",
]
# callback logs before click ACK? Check exact Minecraft GuiScreen:
# trial.armFromRealGui() emits ACK, then screen prints CALLBACK_ACK.
markers[5],markers[6]=markers[6],markers[5]
at=0
for marker in markers:
    where=data.find(marker,at)
    if where<0:
        raise SystemExit("R738_REAL_CLIENT_ACCEPTANCE_FAIL missing "+marker)
    at=where+len(marker)
if any(x in data for x in (
  "R723_REAL_FORGE_GUI_NO_HURT_CAM_FAIL",
  "R738_REAL_FORGE_X11_GUI_CI_ABORT",
  "R733_REAL_FORGE_GUI_CI_SIMULATED_CLICK_SUBMITTED",
)):
    raise SystemExit("R738_REAL_CLIENT_ACCEPTANCE_FAIL refused/fake action")
if "frames=8 nativeRegistered=0" not in data:
    raise SystemExit("R738_REAL_CLIENT_ACCEPTANCE_FAIL eight-frame receipt")
# The test is not accepted merely because a synthetic print statement
# mentions eight frames: require eight source-ordered real Forge render
# START/END witnesses from the separately opted-in R799 trial.
cursor=data.find("R718_REAL_FORGE_NO_HURT_CAM_GUI_CLICK_ACK")
if cursor<0:
    raise SystemExit("R738_REAL_CLIENT_ACCEPTANCE_FAIL missing real GUI source")
for frame in range(1,9):
    start_marker=("R799_REAL_FORGE_RENDER_START_SENTINEL frame="+
        str(frame)+" observedBefore=")
    start=data.find(start_marker,cursor)
    if start<0:
        raise SystemExit("R738_REAL_CLIENT_ACCEPTANCE_FAIL missing START "+str(frame))
    cursor=start+len(start_marker)
    end_marker=("R799_REAL_FORGE_RENDER_END_CONFIRMED frame="+
        str(frame)+" originalRenderer=UNVERIFIED")
    end=data.find(end_marker,cursor)
    if end<0:
        raise SystemExit("R738_REAL_CLIENT_ACCEPTANCE_FAIL missing END "+str(frame))
    cursor=end+len(end_marker)
if "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS" not in data[cursor:]:
    raise SystemExit("R738_REAL_CLIENT_ACCEPTANCE_FAIL render restoration missing")
if "x11Keyboard=1 x11Mouse=1 physicalClickVerified=0" not in data:
    raise SystemExit("R738_REAL_CLIENT_ACCEPTANCE_FAIL source provenance")
if "originalRenderer=UNVERIFIED" not in data:
    raise SystemExit("R738_REAL_CLIENT_ACCEPTANCE_FAIL original renderer provenance")
print("R738_REAL_MINECRAFT_189_X11_GUI_RENDER_PASS "+
      "automatedOSInput=1 physicalClickVerified=0 "+
      "originalRenderer=UNVERIFIED standaloneOriginalClient=UNVERIFIED")
PY
