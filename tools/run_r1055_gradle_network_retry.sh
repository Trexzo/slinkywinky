#!/usr/bin/env bash
# R1055: bounded legacy ForgeGradle Maven transient retry, CI-only.
# Only retry *documented upstream network resolution failures* before
# Minecraft/GameHost/Forge source execution. Never retry a failed GL,
# JNI, game event, compile, regression or original-client acceptance.
# The complete original Gradle output is streamed without forgery.
set -euo pipefail
if [[ "${1:-}" != "--" ]]; then
    echo "R1055_GRADLE_NETWORK_RETRY_REFUSED missing -- delimiter" >&2
    exit 64
fi
shift
if [[ "${1:-}" != "gradle" || "${#}" -lt 3 ]]; then
    echo "R1055_GRADLE_NETWORK_RETRY_REFUSED only explicit gradle supported" >&2
    exit 64
fi
dir="$(mktemp -d "${TMPDIR:-/tmp}/r1055-maven.XXXXXXXX")"
trap 'rm -rf -- "$dir"' EXIT
for attempt in 1 2 3; do
    receipt="$dir/attempt-$attempt.log"
    echo "R1055_GRADLE_ATTEMPT attempt=$attempt max=3 networkOnly=1"
    set +e
    "$@" 2>&1 | tee "$receipt"
    result=${PIPESTATUS[0]}
    set -e
    if [[ "$result" -eq 0 ]]; then
        echo "R1055_GRADLE_EXECUTION_ACCEPTED attempt=$attempt originalCommand=1"
        exit 0
    fi
    # Require BOTH authoritative Maven-domain attribution and an actual
    # transient HTTP/network failure. A compile/build/GL/game failure
    # alone is never admissible for retry.
    maven_failure=0
    if grep -Eq 'maven\.minecraftforge\.net|repo1\.maven\.org|maven\.org' "$receipt" &&
       grep -Eiq 'status code (429|500|502|503|504|524)|failed with code (429|500|502|503|504|524)|HTTP (429|500|502|503|504|524)|ConnectionClosedException|ConnectTimeoutException|Read timed out' "$receipt"; then
        maven_failure=1
    fi
    # Any original-game startup or native/GL receipt means the actual
    # gameplay/identity/Java path has begun: never reset and replay it.
    game_started=0
    if grep -Eq '\[Client thread/|\[SlinkyWinkyPreview\]|R1027_REAL_CLIENT_PLAYER_FIXTURE_INSERTED|R738_REAL_FORGE_OS_INPUT_READY|R1050_REAL_SECOND_INTEGRATED_WORLD_LAUNCH_REQUESTED' "$receipt"; then
        game_started=1
    fi
    if [[ "$attempt" -eq 3 || "$maven_failure" -ne 1 ||
          "$game_started" -ne 0 || "$result" -eq 124 ||
          "$result" -eq 137 ]]; then
        echo "R1055_GRADLE_FAILURE_PRESERVED attempt=$attempt code=$result transientMaven=$maven_failure gameStarted=$game_started" >&2
        exit "$result"
    fi
    echo "R1055_MAVEN_TRANSIENT_NETWORK_RETRY attempt=$attempt status=$result next=$((attempt+1))"
    sleep "$((attempt*3))"
done
exit 1
