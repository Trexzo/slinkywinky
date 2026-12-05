#!/usr/bin/env python3
"""R462 real Java 8 Attach API -> JVMTI breakpoint -> native engine.

Runs a separately compiled disposable Lave;/s()V test class.
NOT Minecraft, an original injector, or proof of a playable client.
"""
import os
import pathlib
import queue
import subprocess
import sys
import tempfile
import threading
import time

loader = pathlib.Path(sys.argv[1]).resolve()
jdk = pathlib.Path(sys.argv[2]).resolve()
java = jdk / "bin" / "java.exe"
javac = jdk / "bin" / "javac.exe"
tools = jdk / "lib" / "tools.jar"
agent = loader.parent / "slinkywinky_agent.dll"
root = pathlib.Path(__file__).resolve().parent
sources = [
    root / "java" / "R462NativeTickTarget.java",
    root / "java" / "R462NativeTickAttach.java",
]
for path in [java, javac, tools, agent, *sources]:
    if not path.is_file():
        raise AssertionError("R462 missing JDK8/agent/test source: " + str(path))

env = dict(os.environ)
env["SLINKYWINKY_R462_TICK_FIXTURE"] = "1"

with tempfile.TemporaryDirectory(prefix="slinky-r462-") as work:
    compiled = pathlib.Path(work)
    build = subprocess.run(
        [str(javac), "-source", "8", "-target", "8",
         "-cp", str(tools), "-d", str(compiled),
         *[str(path) for path in sources]],
        capture_output=True, text=True, timeout=30, env=env)
    if build.returncode != 0:
        raise AssertionError("R462 disposable Java8 fixture compile failed: " +
                             build.stdout + build.stderr)

    target = subprocess.Popen(
        [str(java), "-cp", str(compiled), "R462NativeTickTarget"],
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        universal_newlines=True, bufsize=1, env=env)
    lines = []
    observed = queue.Queue()

    def collect():
        for line in target.stdout:
            line = line.rstrip("\r\n")
            lines.append(line)
            observed.put(line)

    reader = threading.Thread(target=collect, daemon=True)
    reader.start()

    def await_line(marker, timeout=15):
        deadline = time.monotonic() + timeout
        while time.monotonic() < deadline:
            if target.poll() is not None and observed.empty():
                break
            try:
                line = observed.get(timeout=min(0.5, max(0.01,
                                      deadline-time.monotonic())))
            except queue.Empty:
                continue
            if marker in line:
                return line
        raise AssertionError("R462 missing native receipt " + marker +
                             " recent=" + repr(lines[-25:]))

    def attach_once():
        cp = os.pathsep.join((str(compiled), str(tools)))
        result = subprocess.run(
            [str(java), "-cp", cp, "R462NativeTickAttach",
             str(target.pid), str(agent)],
            capture_output=True, text=True, timeout=30, env=env)
        if result.returncode != 0:
            raise AssertionError("R462 Java8 Attach failed: " +
                                 result.stdout + result.stderr)
        return result.stdout

    try:
        await_line("R462_DISPOSABLE_AVE_READY")
        first = attach_once()
        if "R462_DIRECT_NATIVE_TICK_ATTACH_ACCEPTED" not in first:
            # Java 8 HotSpot may not provide breakpoint capabilities during
            # dynamic attachment. That case is a CTest SKIP, never a PASS,
            # and must prove both safe release and repeatable rejection.
            if "R462_DIRECT_NATIVE_TICK_ATTACH_REFUSED" in first:
                await_line("R464_JVMTI_BREAKPOINT_UNAVAILABLE")
                second = attach_once()
                if "R462_DIRECT_NATIVE_TICK_ATTACH_REFUSED" not in second:
                    raise AssertionError("R464 unavailable breakpoint was admitted on retry")
                await_line("R464_JVMTI_BREAKPOINT_UNAVAILABLE")
                if sum("R464_JVMTI_BREAKPOINT_UNAVAILABLE" in x for x in lines) != 2:
                    raise AssertionError("R464 two independent capability probes not observed")
                if any("native tick attachment already reserved/installed" in x or
                       "retry blocked until JVM exit" in x or
                       "read-only game tick probe installed" in x or
                       "GAME_THREAD_TICK_PROBE_PASS" in x for x in lines):
                    raise AssertionError("R464 rejected preflight leaked a native hook or lease")
                print("R464_JAVA8_LIVE_BREAKPOINT_CAPABILITY_BLOCKED no_hooks=1 retry=1")
                sys.exit(77)  # CTest SKIP_RETURN_CODE; no false success claim.
            time.sleep(0.15)
            raise AssertionError(
                "R462 first native agent admission failed: " + first +
                " target_exit=" + repr(target.poll()) +
                " target_diagnostics=" + repr(lines[-60:]))
        await_line("GAME_THREAD_NATIVE_PROBE_PASS")
        await_line("GAME_THREAD_TICK_PROBE_PASS ticks=20 engine=1 disable_err=0 clear_err=0")
        second = attach_once()
        if "R462_DIRECT_NATIVE_TICK_ATTACH_REFUSED" not in second:
            raise AssertionError("R462 repeated native attach was admitted: " + second)
        await_line("native tick attachment already reserved/installed")
        if sum("GAME_THREAD_TICK_PROBE_PASS" in item for item in lines) != 1:
            raise AssertionError("R462 native breakpoint completed more than once")
        if any("GAME_THREAD_NATIVE_PROBE_FAIL" in item or
               "GAME_THREAD_TICK_PROBE_FAIL" in item for item in lines):
            raise AssertionError("R462 native diagnostic reported failure")
        print("R462_JAVA8_DISPOSABLE_AVE_NATIVE_BREAKPOINT_PASS ticks=20")
        print("R462_JVMTI_ENGINE_CLEANUP_AND_REATTACH_DENIAL_PASS")
    finally:
        if target.poll() is None:
            target.terminate()
            try:
                target.wait(timeout=5)
            except subprocess.TimeoutExpired:
                target.kill()
                target.wait(timeout=5)
        reader.join(timeout=3)
