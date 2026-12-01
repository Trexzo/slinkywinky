#!/usr/bin/env python3
"""Read-only Git merge preflight for divergent GUI and gameplay branches.

Does not merge, reset, checkout, stage, write sources, or push. Git's
merge-tree may create unreachable in-memory/git object database entries;
worktree, index, and refs are unaffected.
"""
import argparse
import json
import pathlib
import re
import subprocess
import sys

OID = re.compile(r"^[0-9a-f]{40,64}$")


def git(*args, check=True):
    p = subprocess.run(["git", *args], stdout=subprocess.PIPE,
                       stderr=subprocess.PIPE, check=False)
    if check and p.returncode:
        raise RuntimeError("git " + " ".join(args) + " returned " +
                           str(p.returncode) + ": " +
                           p.stderr.decode("utf-8", "replace")[:1500])
    return p


def names_since(base, branch):
    raw = git("diff", "--name-only", "--no-renames", "-z", base, branch).stdout
    return {p.decode("utf-8", "surrogateescape") for p in raw.split(b"\0") if p}


def inspect(gui, gameplay):
    git("rev-parse", "--is-inside-work-tree")
    a = git("rev-parse", "--verify", gui + "^{commit}").stdout.decode().strip()
    b = git("rev-parse", "--verify", gameplay + "^{commit}").stdout.decode().strip()
    ancestor = git("merge-base", a, b).stdout.decode().strip()
    gui_files = names_since(ancestor, a)
    game_files = names_since(ancestor, b)
    result = {
        "schema": "r392-divergent-branch-preflight-v1",
        "gui_ref": gui,
        "gameplay_ref": gameplay,
        "gui_sha": a,
        "gameplay_sha": b,
        "merge_base": ancestor,
        "gui_unique_commits": int(git("rev-list", "--count", ancestor + ".." + a).stdout),
        "gameplay_unique_commits": int(git("rev-list", "--count", ancestor + ".." + b).stdout),
        "gui_changed_paths": len(gui_files),
        "gameplay_changed_paths": len(game_files),
        "changed_on_both_branches": sorted(gui_files & game_files),
        "gui_only_changed_paths": len(gui_files - game_files),
        "gameplay_only_changed_paths": len(game_files - gui_files),
    }
    # --name-only outputs just conflicting paths, not all changed files.
    # No working-tree merge and no alterations to existing branch refs.
    merge = git("merge-tree", "--write-tree", "--name-only", "--no-messages",
                a, b, check=False)
    if merge.returncode not in (0, 1):
        raise RuntimeError("merge-tree failed: " +
                           merge.stderr.decode("utf-8", "replace")[:2000])
    lines = merge.stdout.decode("utf-8", "surrogateescape").splitlines()
    if not lines or not OID.match(lines[0].strip()):
        raise RuntimeError("Unexpected merge-tree output header")
    result["merge_status"] = "conflicts" if merge.returncode else "clean"
    result["merged_tree_oid"] = lines[0].strip()
    # The first line is an OID, followed by a blank and paths when unmerged.
    conflicts = [line for line in lines[1:] if line.strip()]
    result["conflict_paths"] = sorted(set(conflicts))
    if merge.returncode == 0 and conflicts:
        raise RuntimeError("merge-tree reported paths despite a clean status")
    if merge.returncode == 1 and not conflicts:
        raise RuntimeError("merge-tree reported conflicts without paths")
    result["conflict_count"] = len(result["conflict_paths"])
    result["safe_to_fast_forward_gui_into_gameplay"] = (
        result["gui_unique_commits"] == 0)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--gui", required=True, help="GUI ref or commit SHA")
    parser.add_argument("--gameplay", required=True, help="Gameplay ref or SHA")
    parser.add_argument("--output", type=pathlib.Path,
                        help="Optional JSON file for merge review; existing file refused")
    args = parser.parse_args()
    payload = inspect(args.gui, args.gameplay)
    document = json.dumps(payload, sort_keys=True, indent=2, ensure_ascii=False) + "\n"
    if args.output:
        with args.output.open("x", encoding="utf-8") as f:
            f.write(document)
    print(document, end="")
    print("R392_PREFLIGHT_" + payload["merge_status"].upper(), file=sys.stderr)
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, RuntimeError, subprocess.SubprocessError) as exc:
        print("R392_PREFLIGHT_ERROR: " + str(exc), file=sys.stderr)
        sys.exit(2)
