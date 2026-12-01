#!/usr/bin/env python3
"""R394: capture the *actual* eight Git merge conflicts on a disposable worktree.

Never update source branches, staging refs, the checkout index or source files.
CI artifact contains full stage1/stage2/stage3 files plus real conflict markers.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys

EXPECTED = {
    ".github/workflows/original-189-audit.yml",
    "CMakeLists.txt",
    "include/slinkywinky/menu.hpp",
    "loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
    "loader/java/dev/slinkywinky/instrument/ObservedState.java",
    "src/menu.cpp",
    "tests/java/dev/slinkywinky/attach/MouseQueueOwnerSmoke.java",
    "tests/official_189_render_audit.py",
}


def git(cwd, *args, allowed=(0,)):
    result = subprocess.run(
        ["git", "-C", str(cwd), *args],
        stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False,
    )
    if result.returncode not in allowed:
        raise RuntimeError(
            "git " + " ".join(args) + " rc=" + str(result.returncode) +
            " stderr=" + result.stderr.decode("utf-8", "replace")[:2000]
        )
    return result


def blob(cwd, rev):
    return git(cwd, "show", rev).stdout


def write_bytes(root, path, suffix, data):
    dest = root / (path + suffix)
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_bytes(data)
    return {
        "bytes": len(data),
        "sha256": hashlib.sha256(data).hexdigest(),
        "path": str(dest.relative_to(root)),
    }


def run(source_root, target, outdir, gui_ref, gameplay_ref):
    if os.environ.get("GITHUB_ACTIONS") != "true":
        raise RuntimeError("R394 requires an isolated disposable CI runner")
    if target.exists() or outdir.exists():
        raise RuntimeError("R394 refuses reused target/artifact directory")
    if git(source_root, "status", "--porcelain").stdout.strip():
        raise RuntimeError("Source checkout is not clean")
    gui_sha = git(source_root, "rev-parse", gui_ref + "^{commit}").stdout.decode().strip()
    gameplay_sha = git(source_root, "rev-parse", gameplay_ref + "^{commit}").stdout.decode().strip()
    branch_before = git(source_root, "show-ref", "--heads").stdout
    git(source_root, "worktree", "add", "--detach", str(target), gameplay_sha)
    try:
        # --no-commit is intentional, and this worktree never becomes a branch.
        merge = git(target, "-c", "user.name=R394 CI disposable merge",
                    "-c", "user.email=r394-disposable@localhost.invalid",
                    "merge", "--no-commit", "--no-ff",
                    gui_sha, allowed=(0, 1))
        unresolved = git(target, "diff", "--name-only", "--diff-filter=U", "-z")
        conflicts = {
            x.decode("utf-8", "surrogateescape")
            for x in unresolved.stdout.split(b"\0") if x
        }
        if merge.returncode != 1 or conflicts != EXPECTED:
            raise RuntimeError("Unexpected conflict set / clean merge; no staged integration produced: " +
                               json.dumps(sorted(conflicts)))
        outdir.mkdir(parents=True)
        record = {
            "schema": "r394-unmerged-blob-capture-v1",
            "gui_sha": gui_sha, "gameplay_sha": gameplay_sha,
            "conflict_paths": sorted(conflicts), "conflicts": {},
            "source_refs_mutated": False,
        }
        for path in sorted(conflicts):
            files = {}
            for stage, label in ((1, "base"), (2, "gameplay"), (3, "gui")):
                files[label] = write_bytes(outdir, path, "." + label,
                                           blob(target, ":" + str(stage) + ":" + path))
            unresolved_bytes = (target / path).read_bytes()
            if b"<<<<<<<" not in unresolved_bytes or b">>>>>>>" not in unresolved_bytes:
                raise RuntimeError("Expected unmerged conflict markers missing: " + path)
            files["unresolved"] = write_bytes(outdir, path, ".conflict",
                                              unresolved_bytes)
            record["conflicts"][path] = files
            print("R394_CONFLICT_FILE path=" + path +
                  " sha256_gameplay=" + files["gameplay"]["sha256"] +
                  " sha256_gui=" + files["gui"]["sha256"])
            text = unresolved_bytes.decode("utf-8", "replace").splitlines()
            blocks, collecting, block = [], False, []
            for line in text:
                if line.startswith("<<<<<<< "):
                    collecting = True
                    block = [line]
                elif collecting:
                    block.append(line)
                    if line.startswith(">>>>>>> "):
                        blocks.append(block)
                        collecting = False
            if collecting:
                raise RuntimeError("Unterminated conflict block " + path)
            record["conflicts"][path]["hunk_count"] = len(blocks)
            for i, block in enumerate(blocks):
                # Full conflict text is kept in the artifact; limited logs.
                preview = "\n".join(block)
                if len(preview) > 1600:
                    preview = preview[:1600] + "\n...TRUNCATED; FULL ARTIFACT PRESERVED..."
                print("R394_HUNK_BEGIN path=" + path + " index=" + str(i+1))
                print(preview)
                print("R394_HUNK_END")
        (outdir / "r394-conflicts.json").write_text(
            json.dumps(record, indent=2, sort_keys=True) + "\n",
            encoding="utf-8",
        )
    finally:
        git(source_root, "worktree", "remove", "--force", str(target))
    if git(source_root, "show-ref", "--heads").stdout != branch_before:
        raise RuntimeError("R394 branch refs changed unexpectedly")
    if git(source_root, "status", "--porcelain").stdout.strip():
        raise RuntimeError("R394 modified source checkout")
    print("R394_EXACT_CONFLICT_CAPTURE_PASS count=8 source_refs_unchanged=true")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, default=Path.cwd())
    parser.add_argument("--temp-worktree", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--gui", required=True)
    parser.add_argument("--gameplay", required=True)
    opts = parser.parse_args()
    run(opts.source.resolve(), opts.temp_worktree.resolve(),
        opts.output.resolve(), opts.gui, opts.gameplay)


if __name__ == "__main__":
    try:
        main()
    except Exception as e:
        print("R394_CAPTURE_FAILED: " + str(e), file=sys.stderr)
        sys.exit(1)
