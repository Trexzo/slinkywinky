#!/usr/bin/env python3
"""Read-only, bounded JVM thread evidence for a stalled R1050 CI world unload.

Targets only the isolated, explicitly authorized Minecraft 1.8.9 CI
process. Never signals a JVM, changes gameplay state, or declares acceptance.
"""
import argparse
import os
from pathlib import Path
import shutil
import subprocess

CI_FLAG = b"-Dslinkywinky.r1050TwoWorldStyledCi=true"
UNLOAD_FLAG = b"-Dslinkywinky.r1043StyledUnloadCi=true"
OFFLINE_ACCOUNT = b"R307Offline"
LIMIT = 384 * 1024


def eligible_pids(proc_root=Path("/proc")):
    found = []
    try:
        children = list(proc_root.iterdir())
    except OSError:
        return found
    for entry in children:
        if not entry.name.isdecimal():
            continue
        try:
            args = entry.joinpath("cmdline").read_bytes().split(b"\0")
        except OSError:
            continue
        if CI_FLAG in args and UNLOAD_FLAG in args and OFFLINE_ACCOUNT in args:
            found.append(int(entry.name))
    return sorted(found)


def capture(destination, phase, proc_root=Path("/proc"), jcmd=None):
    destination = Path(destination)
    if destination.name != "r1050-world-unload-jvm-thread-dump.txt":
        raise ValueError("unexpected R1050 diagnostic file name")
    destination.parent.mkdir(parents=True, exist_ok=True)
    pids = eligible_pids(proc_root)
    status = "target-not-unique"
    pid = None
    data = b""
    if len(pids) == 1:
        pid = pids[0]
        # Recheck the PID immediately before attaching. Never touch a Gradle
        # JVM or arbitrary process just because a PID was once enumerated.
        if eligible_pids(proc_root) != [pid]:
            status = "target-changed"
        else:
            command = jcmd
            if command is None:
                java_home = os.environ.get("JAVA_HOME")
                preferred = Path(java_home, "bin", "jcmd") if java_home else None
                command = str(preferred) if preferred and preferred.is_file() else shutil.which("jcmd")
            if not command:
                status = "jcmd-unavailable"
            else:
                try:
                    result = subprocess.run(
                        [str(command), str(pid), "Thread.print", "-l"],
                        stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                        timeout=10, check=False)
                    data = result.stdout or b""
                    status = "captured" if result.returncode == 0 else "jcmd-failed"
                except subprocess.TimeoutExpired:
                    status = "jcmd-timeout"
                except OSError:
                    status = "jcmd-error"
    # Bound evidence and avoid reproducing full process command lines or
    # environment variables. A failed attach is evidence, not acceptance.
    safe_phase = "".join(c for c in phase[:110] if c.isalnum() or c in " _.-")
    header = ("R1050_WORLD_UNLOAD_DIAGNOSTIC status=" + status +
              " matchingJvms=" + str(len(pids)) +
              " pid=" + (str(pid) if pid is not None else "none") +
              " phase=" + safe_phase +
              " truncated=" + str(len(data) > LIMIT).lower() + "\n")
    destination.write_bytes(header.encode("ascii", "replace") + data[:LIMIT])
    return status


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--out", required=True)
    parser.add_argument("--phase", required=True)
    args = parser.parse_args()
    state = capture(args.out, args.phase)
    print("R1050_WORLD_UNLOAD_DIAGNOSTIC " + state +
          " artifact=" + Path(args.out).name)
