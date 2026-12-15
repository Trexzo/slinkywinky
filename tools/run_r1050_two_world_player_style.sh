#!/usr/bin/env bash
# R1050: first-party R308 JNI across TWO actual isolated WorldClients,
# 64 styled GL frames and native event26 in EACH distinct world, same JNI.
# Only one synthetic client-world player in a CI-only singleplayer world.
# No commercial renderer, real network player, or physical input proof.
set -euo pipefail
export SLINKYWINKY_R1027_PLAYER_SCREEN_CI=1
export SLINKYWINKY_R1034_STYLED_SCREEN_CI=1
export SLINKYWINKY_R1043_STYLED_UNLOAD_CI=1
export SLINKYWINKY_R1050_TWO_WORLD_CI=1
log="${RUNNER_TEMP:-/tmp}/r1050-real-minecraft-two-world-style.log"
echo "R1027_REAL_SCREEN_GAME_LOG=$log"
timeout --signal=TERM 900s gradle --no-daemon -p experimental/forge189 \
    -Pr1027RealPlayerScreenCi -Pr1034StyledPlayerScreenCi -Pr1043StyledUnloadCi -Pr1050TwoWorldStyledCi runClient --stacktrace > "$log" 2>&1 &
game_pid=$!
cleanup(){
    if kill -0 "$game_pid" 2>/dev/null; then
        kill "$game_pid" 2>/dev/null || true
    fi
}
trap cleanup EXIT
fail(){
    echo "R1029_REAL_PLAYER_SCREEN_ACCEPTANCE_FAIL $*" >&2
    # Capture genuine JVM stacks while the CI-only Minecraft process is
    # still alive. Only a failed post-disconnect marker triggers this.
    # Do not retry, repair or synthesize missing world-unload receipts.
    if grep -Fq "R1280_LOCAL_CLIENT_PACKET_READ_PAUSED" "$log" 2>/dev/null ||
       grep -Fq "R1043_REAL_MINECRAFT_189_NETWORK_CLOSE_REQUESTED" "$log" 2>/dev/null; then
        python3 tools/capture_r1050_world_unload_hang.py \
            --out "${RUNNER_TEMP:-/tmp}/r1050-world-unload-jvm-thread-dump.txt" \
            --phase "$*" || true
    fi
    tail -n 120 "$log" >&2 || true
    return 1
}
await_marker(){
    local marker="$1" bound="$2" i
    for ((i=0;i<bound;i++)); do
        if grep -Fq "$marker" "$log" 2>/dev/null; then
            echo "R1027_MINECRAFT_MARKER_FOUND $marker"
            return 0
        fi
        # R1033: never silently wait through a first-party JNI, GL or
        # world-owner abort. The previous failure left an apparently live
        # Minecraft client for ~80 seconds after the source renderer stopped.
        if grep -Eq 'R305_SOURCE_RENDER_FAIL|R305_SOURCE_DISPATCH_FAIL|R1029_REAL_PLAYER_SCREEN_GL_ABORT|R1027_REAL_PLAYER_ESP_FIXTURE_ABORT' "$log" 2>/dev/null; then
            fail "first-party Minecraft source aborted before $marker"
            return 1
        fi
        if ! kill -0 "$game_pid" 2>/dev/null; then
            fail "Minecraft terminated before $marker"
            return 1
        fi
        sleep 1
    done
    fail "missing actual real-game R299 event7 marker $marker"
    return 1
}
await_marker "R1027_REAL_PLAYER_SCREEN_CI_SOURCE_GATE_PASS" 380
await_marker "R1050_SECOND_WORLD_CI_SOURCE_GATE_PASS" 60
await_marker "R1043_STYLED_WORLD_UNLOAD_CI_SOURCE_GATE_PASS" 60
await_marker "R1034_REAL_STYLED_PLAYER_CI_SOURCE_GATE_PASS" 60
await_marker "R1032_EXACT_R300_SCREEN_CI_ADMISSION status=PASS" 60
await_marker "R307_SOURCE_SCREEN_ISOLATION_GATE_PASS" 60
await_marker "R307_LOCAL_WORLD_REQUESTED" 120
await_marker "R1027_REAL_CLIENT_PLAYER_FIXTURE_INSERTED" 120
await_marker "R1034_REAL_CPP_PLAYER_SOURCE_STYLE_STAGED" 120
await_marker "R1027_REAL_CPP_PLAYER_EVENT18_ROWS_READY" 150
await_marker "R1034_REAL_CPP_R308_NATIVE_STYLE_EVENT7_PASS" 150
await_marker "R1028_REAL_PLAYER_EVENT7_NATIVE_SCREEN_PASS" 150
await_marker "R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS" 150
await_marker "R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS" 150
await_marker "R1043_REAL_STYLED_RENDER_EPOCH_READY" 40
await_marker "R1280_LOCAL_CLIENT_PACKET_READ_PAUSED" 120
await_marker "R1043_REAL_MINECRAFT_189_WORLDCLIENT_UNLOAD_REQUESTED" 120
await_marker "R1043_REAL_MINECRAFT_189_NETWORK_CLOSE_REQUESTED" 120
await_marker "R305_SOURCE_EVENT26_UNLOAD_PASS" 60
await_marker "R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS" 60
await_marker "R1050_REAL_FIRST_WORLD_NATIVE_EVENT26_RETIRED" 60
await_marker "R1050_REAL_MINECRAFT_SECOND_WORLD_REJOIN_ADMITTED" 60
await_marker "R1050_REAL_SECOND_INTEGRATED_WORLD_LAUNCH_REQUESTED" 120
await_marker "R1050_REAL_CLIENT_PLAYER_FIXTURE_INSERTED world=2" 180
await_marker "R1050_REAL_SECOND_WORLD_CPP_R299_R308_OWNER_READY" 180
await_marker "R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE" 180
await_marker "R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS" 180
await_marker "R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS" 120
wait "$game_pid"
export R1027_REAL_SCREEN_LOG="$log"
python3 - <<'PY'
import os,re,pathlib
data=pathlib.Path(os.environ["R1027_REAL_SCREEN_LOG"]).read_text(
    encoding="utf-8",errors="replace")
markers=[
 "R1027_REAL_PLAYER_SCREEN_CI_SOURCE_GATE_PASS",
 "R1050_SECOND_WORLD_CI_SOURCE_GATE_PASS",
 "R1043_STYLED_WORLD_UNLOAD_CI_SOURCE_GATE_PASS",
 "R1034_REAL_STYLED_PLAYER_CI_SOURCE_GATE_PASS",
 "R1032_EXACT_R300_SCREEN_CI_ADMISSION status=PASS",
 "R307_SOURCE_SCREEN_ISOLATION_GATE_PASS",
 "R307_LOCAL_WORLD_REQUESTED",
 "R1027_REAL_CLIENT_PLAYER_FIXTURE_INSERTED",
 "R1034_REAL_CPP_PLAYER_SOURCE_STYLE_STAGED",
 "R1027_REAL_CPP_PLAYER_EVENT18_ROWS_READY",
 "R1034_REAL_CPP_R308_NATIVE_STYLE_EVENT7_PASS",
 "R1028_REAL_PLAYER_EVENT7_NATIVE_SCREEN_PASS",
 "R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS",
 "R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS",
 "R1043_REAL_STYLED_RENDER_EPOCH_READY",
 "R1280_LOCAL_CLIENT_PACKET_READ_PAUSED",
 "R1043_REAL_MINECRAFT_189_WORLDCLIENT_UNLOAD_REQUESTED",
 "R1043_REAL_MINECRAFT_189_NETWORK_CLOSE_REQUESTED",
 "R305_SOURCE_EVENT26_UNLOAD_PASS",
 "R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS",
 "R1050_REAL_FIRST_WORLD_NATIVE_EVENT26_RETIRED",
 "R1050_REAL_MINECRAFT_SECOND_WORLD_REJOIN_ADMITTED",
 "R1050_REAL_SECOND_INTEGRATED_WORLD_LAUNCH_REQUESTED",
 "R1050_REAL_CLIENT_PLAYER_FIXTURE_INSERTED world=2",
 "R1050_REAL_SECOND_WORLD_CPP_R299_R308_OWNER_READY",
 "R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE",
 "R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS",
 "R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS",
]
at=0
for marker in markers:
    where=data.find(marker,at)
    if where<0:raise SystemExit("R1029_REAL_SCREEN_SOURCE_FAIL missing/late "+marker)
    at=where+len(marker)
if any(token in data for token in (
 "R1027_REAL_PLAYER_ESP_FIXTURE_ABORT",
 "R1029_REAL_PLAYER_SCREEN_GL_ABORT",
 "R306_PLAYER_SCREEN_FAIL",
 "R305_SOURCE_EVENT7_FAIL",
 "R305_SOURCE_RENDER_FAIL",
 "R305_SOURCE_DISPATCH_FAIL",
 "R1024_REAL_MINECRAFT_189_PLAYER_ESP_JNI_GL_CI_PASS",
 "originalCommercialPixels=VERIFIED",
 "originalEvent7=VERIFIED",
)):
    raise SystemExit("R1029_REAL_SCREEN_SOURCE_FAIL aborted, cross-profile or forged")
native=re.search(
    r"R1027_REAL_CPP_PLAYER_EVENT18_ROWS_READY source=real_R300_R301_CPP_R299 nativeRows=(\d+) rawPlayers=(\d+)",data)
overlay=re.search(
    r"R1028_REAL_PLAYER_EVENT7_NATIVE_SCREEN_PASS source=real_R299_event7 rectangles=(\d+) nativeRows=(\d+) normalizedHealth=([0-9.]+) normalizedAbsorption=([0-9.]+)",data)
done=re.search(
    r"R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS frames=64 latestRectangles=(\d+)",data)
if (not native or int(native.group(1))!=1 or int(native.group(2))<2 or
    not overlay or int(overlay.group(1))!=1 or int(overlay.group(2))!=1 or
    abs(float(overlay.group(3))-(14/22))>.01 or
    abs(float(overlay.group(4))-(2/12))>.01 or
    not done or int(done.group(1))!=1):
    raise SystemExit("R1029_REAL_SCREEN_SOURCE_FAIL native rows or health")
stage=re.search(
    r"R1034_REAL_CPP_PLAYER_SOURCE_STYLE_STAGED source=real_R300_CPP_R308 stageBeforeEvent0=1 rawPlayers=(\d+)",data)
style=re.search(
    r"R1034_REAL_CPP_R308_NATIVE_STYLE_EVENT7_PASS source=real_CPP_JNI_R299_R308 styledRows=(\d+) rgb=0\.2,0\.65,0\.9 lineWidth=1\.5",data)
finished=re.search(
    r"R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS frames=64 latestStyledRows=(\d+)",data)
if (not stage or int(stage.group(1))!=2 or
    not style or int(style.group(1))!=1 or
    not finished or int(finished.group(1))!=1 or
    "sourceFixturePalette=1 playerEspWorldWrites=0" not in data or
    "originalClientSettings=UNVERIFIED" not in data or
    "originalGuiSettings=UNVERIFIED" not in data):
    raise SystemExit("R1035_REAL_STYLED_SOURCE_FAIL native R308 or 64 GL row mismatch")
unloaded=re.search(
    r"R1043_REAL_MINECRAFT_189_WORLDCLIENT_UNLOAD_REQUESTED afterStyledFrames=64 realWorldToNull=1 firstPartyNativeSessionStillAlive=1",data)
retired=re.search(
    r"R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS nativeRows=0 nativeR308StaleStyleDenied=1 javaStaleStyleDenied=1 realWorldAbsent=1 priorStyledFrames=64 originalClientLifecycle=UNVERIFIED",data)
if (not unloaded or not retired or
    "R305_SOURCE_EVENT26_UNLOAD_PASS rows=0 gameWrites=0" not in data or
    data.find("R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS") >
       data.find("R1043_REAL_MINECRAFT_189_WORLDCLIENT_UNLOAD_REQUESTED") or
    data.find("R1043_REAL_MINECRAFT_189_WORLDCLIENT_UNLOAD_REQUESTED") >
       data.find("R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS")):
    raise SystemExit("R1043_REAL_CLIENT_WORLD_RETIRE_FAIL no actual event26 native stale-style rejection")
if ("projection=R307_source_eight_corners" not in data or
    "camera=Forge_world_matrix glError=0" not in data or
    "nativeController=R299 sourceEvent7=1" not in data or
    "clientFixtureWrites=1 playerEspWorldWrites=0" not in data or
    "syntheticClientPlayer=1 originalEvent7=UNVERIFIED" not in data or
    "originalCommercialPixels=UNVERIFIED" not in data):
    raise SystemExit("R1029_REAL_SCREEN_SOURCE_FAIL original source provenance")
first=re.search(
    r"R1050_REAL_FIRST_WORLD_NATIVE_EVENT26_RETIRED world=1 nativeRows=0 styleDenied=1 sameNativeHandlePreserved=1",data)
fixture=re.search(
    r"R1050_REAL_CLIENT_PLAYER_FIXTURE_INSERTED world=2 clientWorldFixtureWritesThisWorld=1 originalNetworkPlayer=UNVERIFIED",data)
ready=re.search(
    r"R1050_REAL_SECOND_WORLD_CPP_R299_R308_OWNER_READY world=2 sourceEvent18=1 newWorldToken=1 newPlayerToken=1 generationAdvanced=1 sameJNISession=1 nativePlayerRows=1 originalMultiplayerPlayer=UNVERIFIED",data)
active_denial=re.search(
    r"R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE nativeRead=1 staleWorldDenied=1 currentWorldStyleReady=1 sameJNISession=1 generationAdvanced=1 originalCommercialLifecycle=UNVERIFIED",data)
second=re.search(
    r"R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS world=2 frames=64 nativeStyledRows=1 sourceEvent7=1 glError=0 newWorldEpoch=1 sameJNISession=1 originalCommercialPixels=UNVERIFIED",data)
closed=re.search(
    r"R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS world=2 afterStyledFrames=64 nativeRows=0 oldWorldStylesDenied=1 sameJNISession=1 originalStandaloneLifecycle=UNVERIFIED",data)
if (not first or not fixture or not ready or not active_denial or
    not second or not closed or
    data.count("R1027_REAL_CLIENT_PLAYER_FIXTURE_INSERTED source=EntityOtherPlayerMP")!=2 or
    data.count("R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS frames=64")!=2 or
    data.count("R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS nativeRows=0")!=2 or
    data.count("R305_SOURCE_EVENT26_UNLOAD_PASS rows=0 gameWrites=0")!=2 or
    data.count("R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE")!=1 or
    data.count("R1280_LOCAL_CLIENT_PACKET_READ_PAUSED")!=2 or
    data.count("R1043_REAL_MINECRAFT_189_NETWORK_CLOSE_REQUESTED")!=2 or
    data.count("R1050_REAL_SECOND_INTEGRATED_WORLD_LAUNCH_REQUESTED")!=1 or
    data.count("R1050_REAL_CLIENT_PLAYER_FIXTURE_INSERTED world=2")!=1 or
    "originalClientLifecycle=VERIFIED" in data or
    "originalCommercialPixels=VERIFIED" in data):
    raise SystemExit("R1050_REAL_TWO_WORLD_CLIENT_FAIL missing or forged dual-world JNI GL/e26")
print("R1050_REAL_MINECRAFT_189_TWO_WORLD_R308_JNI_GL_EVENT26_PASS "+
      "realWorlds=2 firstPartyCppJNI=1 independentWorldFixtures=2 "+
      "styledGlFramesEach=64 realNativeEvent26Each=1 "+
      "sameJNISession=1 generationsDistinct=1 staleStylesDenied=1 "+
      "activeSecondWorldRejectsFirstWorldStyle=1 "+
      "originalCommercialRuntime=UNVERIFIED")
print("R1043_REAL_MINECRAFT_189_NATIVE_STYLE_WORLD_UNLOAD_PASS "+
      "firstPartyR308=1 realGLFrames=64 event26=1 "+
      "nativeStaleStyleDenied=1 javaStaleStyleDenied=1 "+
      "originalCommercialLifecycle=UNVERIFIED")
print("R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_PASS "+
      "source=real_R299_R308_CPP event7=1 frames=64 "+
      "styledRows=1 rgb=0.2/0.65/0.9 originalGuiSettings=UNVERIFIED")
print("R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_PASS "+
      "source=real_R299_cpp_event7 frames=64 visibleRectangles=1 "+
      "glError=0 fixtureWorldWrites=1 playerEspWorldWrites=0 "+
      "originalCommercialPixelParity=UNVERIFIED")
PY
