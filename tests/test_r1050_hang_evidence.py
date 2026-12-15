"""Bounded, opt-in R1050 stalled-world JVM diagnostics; no live game needed."""
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
import subprocess

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "tools"))
from capture_r1050_world_unload_hang import capture, eligible_pids, LIMIT

class R1050HangEvidence(unittest.TestCase):
    def make_proc(self, root, pid, *argv):
        entry = root / str(pid)
        entry.mkdir()
        (entry / "cmdline").write_bytes(b"\0".join(
            value.encode("ascii") for value in argv) + b"\0")

    def test_scoped_exact_jvm_and_bounded_output(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            proc = root / "proc"
            proc.mkdir()
            self.make_proc(proc, 41, "java",
                "-Dslinkywinky.r1050TwoWorldStyledCi=true",
                "-Dslinkywinky.r1043StyledUnloadCi=true", "R307Offline")
            self.make_proc(proc, 42, "java",
                "-Dslinkywinky.r1050TwoWorldStyledCi=true", "OtherAccount")
            self.make_proc(proc, 43, "java", "org.gradle.launcher.GradleMain")
            self.assertEqual(eligible_pids(proc), [41])
            out = root / "r1050-world-unload-jvm-thread-dump.txt"
            with patch("capture_r1050_world_unload_hang.subprocess.run",
                       return_value=subprocess.CompletedProcess(
                           [], 0, b"x" * (LIMIT + 2048))) as call:
                self.assertEqual(capture(out, "first-unload", proc, "jcmd"),
                                 "captured")
            call.assert_called_once_with(
                ["jcmd", "41", "Thread.print", "-l"],
                stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                timeout=10, check=False)
            raw = out.read_bytes()
            self.assertIn(b"status=captured", raw)
            self.assertIn(b"truncated=true", raw)
            self.assertLessEqual(len(raw), LIMIT + 230)

    def test_no_unscoped_process_or_false_success(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            proc = root / "proc"
            proc.mkdir()
            self.make_proc(proc, 41, "java",
                "-Dslinkywinky.r1050TwoWorldStyledCi=true", "R307Offline")
            out = root / "r1050-world-unload-jvm-thread-dump.txt"
            with patch("capture_r1050_world_unload_hang.subprocess.run") as call:
                self.assertEqual(capture(out, "missing-jvm", proc, "jcmd"),
                                 "target-not-unique")
                call.assert_not_called()
            self.assertIn(b"status=target-not-unique", out.read_bytes())

    def test_duplicate_target_refused(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            proc = root / "proc"
            proc.mkdir()
            for pid in (71,72):
                self.make_proc(proc, pid, "java",
                    "-Dslinkywinky.r1050TwoWorldStyledCi=true",
                    "-Dslinkywinky.r1043StyledUnloadCi=true", "R307Offline")
            out = root / "r1050-world-unload-jvm-thread-dump.txt"
            with patch("capture_r1050_world_unload_hang.subprocess.run") as call:
                self.assertEqual(capture(out, "duplicate", proc, "jcmd"),
                                 "target-not-unique")
                call.assert_not_called()

    def test_jcmd_timeout_preserves_diagnostic_without_fake_success(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            proc = root / "proc"
            proc.mkdir()
            self.make_proc(proc, 123, "java",
                "-Dslinkywinky.r1050TwoWorldStyledCi=true",
                "-Dslinkywinky.r1043StyledUnloadCi=true", "R307Offline")
            out = root / "r1050-world-unload-jvm-thread-dump.txt"
            with patch("capture_r1050_world_unload_hang.subprocess.run",
                       side_effect=subprocess.TimeoutExpired("jcmd",10)):
                self.assertEqual(capture(out, "first-unload", proc, "jcmd"),
                                 "jcmd-timeout")
            self.assertIn(b"status=jcmd-timeout", out.read_bytes())

if __name__ == "__main__":
    unittest.main()
